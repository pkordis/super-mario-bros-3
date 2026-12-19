-- Captures the original game's spade-panel bonus game in Mesen, headless:
--
--   Mesen.exe --testrunner <smb3.nes> capture_spade_game.lua
--
-- Boots a 1-player game, puts the player on World 1's spade panel (map row 4, column 8: World_Map_Y $60,
-- World_Map_X $80), sets World_Map_Power and Player_Current, and presses A. In the bonus room it saves a screenshot
-- once Toad's text is written, with the PPU state. In the roulette it stops the rows (Roulette_Speed 0) and holds
-- them at chosen positions (Roulette_PosHi & 1 : Roulette_Pos, 0..511), one screenshot each. Then it forces each
-- reward (Roulette_RunState 4, Roulette_Lives 2, 3 and 5) and saves the "n UP" once it stops rising.
--
-- Environment variables (Mesen's script I/O access must be on, as for trace_objects.lua):
--   SPADE_OUT     output folder, with a trailing slash (default %TEMP%/spade/)
--   SPADE_POWER   World_Map_Power: 0 small, 1 big, 3 raccoon, ... (default 0)
--   SPADE_PLAYER  Player_Current: 0 Mario, 1 Luigi (default 0)
--   SPADE_DEBUG   if set, also a screenshot and a log line every 100 frames
--
-- Writes room.png, room_ppu.txt, roulette_<name>.png, roulette_ppu.txt, reward_<n>.png and log.txt.
-- Screenshots are 256 x 240, the whole NES picture (scanline = y). RAM addresses are from smb3dasm/smb3.asm.
-- Works with Mesen 0.9.x; Mesen 2 names are used when present.

local mesen2 = emu.memType.nesMemory ~= nil
local CPU = mesen2 and emu.memType.nesMemory or emu.memType.cpu
local PPU = mesen2 and emu.memType.nesPpuMemory or emu.memType.ppu
local PALETTE = mesen2 and emu.memType.nesPaletteRam or emu.memType.palette
local OAM = mesen2 and emu.memType.nesSpriteRam or emu.memType.oam

local OUT = os.getenv("SPADE_OUT") or ((os.getenv("TEMP") or ".") .. "/spade/")
local POWER = tonumber(os.getenv("SPADE_POWER") or "0")
local PLAYER = tonumber(os.getenv("SPADE_PLAYER") or "0")
local DEBUG = os.getenv("SPADE_DEBUG") ~= nil

local WORLD_MAP_Y = 0x75
local WORLD_MAP_XHI = 0x77
local WORLD_MAP_X = 0x79
local VERT_SCROLL = 0xFC
local HORZ_SCROLL = 0xFD
local ROULETTE_POS = 0x400
local ROULETTE_POSHI = 0x403
local ROULETTE_RUNSTATE = 0x40B
local ROULETTE_XUPY = 0x40C
local ROULETTE_SPEED = 0x40F
local ROULETTE_STOPCNT = 0x412
local ROULETTE_POSFRAC = 0x415
local BONUS_GAMESTATE = 0x440
local LEVEL_TILESET = 0x70A
local PLAYER_CURRENT = 0x726
local MAP_OPERATION = 0x729
local WORLD_MAP_POWER = 0x746
local ROULETTE_LIVES = 0x7FF7

-- Roulette positions to hold, one per band (s = PosHi & 1 : Pos)
local HOLDS = {
    {"s000", 0, 0, 0}, {"s128", 128, 128, 128}, {"s256", 256, 256, 256}, {"s384", 384, 384, 384},
    {"s001", 1, 1, 1}, {"s100", 100, 100, 100}, {"s300", 300, 300, 300}, {"s511", 511, 511, 511},
    {"bands", 0, 170, 340}, {"bands2", 256, 64, 448},
    -- Row 4 of name table $2400 (all pink) swapped for the border tile $FF while shown: shows band 1's first line
    {"edge", 256, 256, 256, true},
}
local REWARDS = {2, 3, 5}
local MARK_ROW = 0x2480
local PINK = 0xFE
local BORDER = 0xFF
local HOLD_FRAMES = 4
local REWARD_FRAMES = 60

local log = io.open(OUT .. "log.txt", "w")
local frame = 0
local pressA = -1
local pressStart = {400, 600, 800}
local phase = "boot"
local phaseFrame = 0
local hold = 1
local reward = 1
local held = nil

local function r(address) return emu.read(address, CPU) end
local function w(address, value) emu.write(address, value, CPU) end
local function say(text) log:write(string.format("%5d %s\n", frame, text)); log:flush() end

local function shot(name)
    local file = io.open(OUT .. name .. ".png", "wb")
    file:write(emu.takeScreenshot())
    file:close()
end

local function dump(name)
    local file = io.open(OUT .. name .. ".txt", "w")
    local function block(title, memory, first, count)
        file:write(title .. "\n")
        for line = 0, count - 1, 32 do
            local bytes = {}
            for i = 0, 31 do bytes[#bytes + 1] = string.format("%02X", emu.read(first + line + i, memory)) end
            file:write(table.concat(bytes, " ") .. "\n")
        end
    end
    block("nametables $2000", PPU, 0x2000, 0x1000)
    block("palette", PALETTE, 0, 32)
    block("oam", OAM, 0, 256)
    file:write(string.format("Vert_Scroll %02X Horz_Scroll %02X\n", r(VERT_SCROLL), r(HORZ_SCROLL)))
    file:close()
end

local function holdRows(values)
    for row = 0, 2 do
        w(ROULETTE_SPEED + row, 0)
        w(ROULETTE_POSFRAC + row, 0)
        w(ROULETTE_POS + row, values[row + 1] & 0xFF)
        w(ROULETTE_POSHI + row, values[row + 1] >> 8)
    end
end

local function onInput()
    local start = false
    for _, at in ipairs(pressStart) do
        if frame >= at and frame < at + 5 then start = true end
    end
    local a = pressA >= 0 and frame >= pressA and frame < pressA + 5
    -- Both pads, as Luigi's turn may read the second one
    for port = 0, 1 do
        if mesen2 then
            emu.setInput({start = start, a = a}, port)
        else
            emu.setInput(port, {start = start, a = a})
        end
    end
end

local function onFrame()
    frame = frame + 1
    phaseFrame = phaseFrame + 1
    if held then holdRows(held) end
    if DEBUG and frame % 100 == 0 then
        shot(string.format("debug_%04d", frame))
        say(string.format("phase %s tileset %d operation %d game state %d", phase, r(LEVEL_TILESET), r(MAP_OPERATION), r(BONUS_GAMESTATE)))
    end
    if phase == "boot" and frame >= 900 and r(MAP_OPERATION) == 13 then
        -- The current player's map position only: two players on one spot start a 2P Vs battle
        w(WORLD_MAP_Y + PLAYER, 0x60)
        w(WORLD_MAP_XHI + PLAYER, 0)
        w(WORLD_MAP_X + PLAYER, 0x80)
        w(WORLD_MAP_POWER + PLAYER, POWER)
        w(PLAYER_CURRENT, PLAYER)
        pressA = frame + 20
        phase, phaseFrame = "map", 0
        say(string.format("on the spade panel, power %d, player %d", POWER, PLAYER))
    elseif phase == "map" and r(LEVEL_TILESET) == 15 and r(BONUS_GAMESTATE) == 8 then
        phase, phaseFrame = "room", 0
    elseif phase == "room" and phaseFrame == 10 then
        shot("room")
        dump("room_ppu")
        say("room")
        pressA = frame + 5
        phase, phaseFrame = "enter", 0
    elseif phase == "enter" and r(LEVEL_TILESET) == 16 and r(ROULETTE_RUNSTATE) == 1 then
        phase, phaseFrame = "roulette", 0
    elseif phase == "roulette" then
        local entry = HOLDS[hold]
        if phaseFrame == 1 then
            held = {entry[2], entry[3], entry[4]}
            if entry[5] then
                for i = 0, 31 do emu.write(MARK_ROW + i, BORDER, PPU) end
            end
        elseif phaseFrame == HOLD_FRAMES then
            shot("roulette_" .. entry[1])
            if entry[5] then
                for i = 0, 31 do emu.write(MARK_ROW + i, PINK, PPU) end
            end
            say("roulette_" .. entry[1])
            if hold == 1 then dump("roulette_ppu") end
            hold = hold + 1
            phaseFrame = 0
            if hold > #HOLDS then phase = "reward" end
        end
    elseif phase == "reward" then
        if phaseFrame == 1 then
            held = {0, 0, 0}
            w(ROULETTE_LIVES, REWARDS[reward])
            w(ROULETTE_XUPY, 240)
            w(ROULETTE_STOPCNT, 0)
            w(ROULETTE_RUNSTATE, 4)
        elseif phaseFrame == REWARD_FRAMES then
            shot("reward_" .. REWARDS[reward])
            say(string.format("reward_%d y=%d", REWARDS[reward], r(ROULETTE_XUPY)))
            if reward == 1 then dump("reward_ppu") end
            reward = reward + 1
            phaseFrame = 0
            if reward > #REWARDS then
                log:close()
                emu.stop(0)
            end
        end
    end
    if frame > 6000 then
        say("timed out in phase " .. phase)
        log:close()
        emu.stop(1)
    end
end

emu.addEventCallback(onInput, emu.eventType.inputPolled)
emu.addEventCallback(onFrame, emu.eventType.endFrame)
