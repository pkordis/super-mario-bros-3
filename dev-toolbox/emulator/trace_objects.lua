-- Mesen Lua script: traces every object slot holding OBJECT_ID, frame by frame, from SMB3's RAM.
--
-- Load it in Mesen's script window (Debug > Script Window, then File > Open) and press Run. Works in Mesen and Mesen 2.
-- For the per-frame CSV, allow file access first: in the script window, Settings (or Script > Settings) >
-- "Allow access to I/O and OS functions". Without it only the event lines are logged, in the script window.
--
-- Output:
--   * CSV_PATH: one row per frame per traced slot (positions, velocities, facing, clocks, detection bits) plus the
--     player's position and the horizontal scroll.
--   * The script window log: spawns, deletions, every facing change, and every 64-tick grounded re-face beat.
--
-- RAM addresses come from smb3dasm/smb3.asm (the in-level context of $75-$F3).

local OBJECT_ID = 0x73 -- OBJ_PARAGOOMBA (hopping red Para-Goomba). 0x74 is the mini-goomba dispenser.
local CSV_PATH = (os and os.getenv and os.getenv("USERPROFILE") or ".") .. "/smb3-object-trace.csv"

local A = {
    Horz_Scroll_Hi = 0x12,
    Counter_1 = 0x15,
    Player_XHi = 0x75, Objects_XHi = 0x76,
    Objects_Var4 = 0x7F,
    Player_YHi = 0x87, Objects_YHi = 0x88,
    Player_X = 0x90, Objects_X = 0x91,
    Objects_Var5 = 0x9A,
    Player_Y = 0xA2, Objects_Y = 0xA3,
    Player_XVel = 0xBD, Objects_XVel = 0xBE,
    Player_HaltGame = 0xCE,
    Player_YVel = 0xCF, Objects_YVel = 0xD0,
    Player_InAir = 0xD8,
    Objects_DetStat = 0xD9,
    Horz_Scroll = 0xFD,
    Objects_Timer = 0x0518,
    Objects_SpawnIdx = 0x0659,
    Objects_State = 0x0661,
    Level_ObjectID = 0x0671,
    Objects_FlipBits = 0x0679,
    Objects_XVelFrac = 0x074E,
    Objects_YVelFrac = 0x0760,
}

local memType = emu.memType.nesDebug or emu.memType.cpuDebug or emu.memType.nesMemory or emu.memType.cpu

local function u8(address)
    return emu.read(address, memType) & 0xFF
end

local function s8(address)
    local value = u8(address)
    return value >= 128 and value - 256 or value
end

local function word(hi, lo)
    return u8(hi) * 256 + u8(lo)
end

local csv = nil
if io and io.open then
    csv = io.open(CSV_PATH, "w")
end
if csv then
    csv:write("frame,counter1,halt,scrollX,playerX,playerY,playerXVel,playerYVel,playerInAir,"
        .. "slot,state,spawnIdx,x,y,xVel,yVel,facingRight,var4,var5,timer,detStat,xFrac,yFrac\n")
    emu.log("Writing the per-frame trace to " .. CSV_PATH)
else
    emu.log("No file access: logging events only. Enable I/O access in the script settings for the CSV.")
end

local frame = 0
local previous = {}

local function onEndFrame()
    frame = frame + 1
    local scrollX = u8(A.Horz_Scroll_Hi) * 256 + u8(A.Horz_Scroll)
    local playerX = word(A.Player_XHi, A.Player_X)
    local playerY = word(A.Player_YHi, A.Player_Y)
    for slot = 0, 7 do
        local state = u8(A.Objects_State + slot)
        local traced = state ~= 0 and u8(A.Level_ObjectID + slot) == OBJECT_ID
        local before = previous[slot]
        if traced then
            local x = word(A.Objects_XHi + slot, A.Objects_X + slot)
            local y = word(A.Objects_YHi + slot, A.Objects_Y + slot)
            local facingRight = u8(A.Objects_FlipBits + slot) ~= 0 and 1 or 0
            local var5 = u8(A.Objects_Var5 + slot)
            local detStat = u8(A.Objects_DetStat + slot)
            local var4 = slot <= 4 and u8(A.Objects_Var4 + slot) or -1
            if before == nil then
                emu.log(string.format("f=%d slot %d SPAWN x=%d y=%d facingRight=%d player x=%d scroll=%d",
                    frame, slot, x, y, facingRight, playerX, scrollX))
            elseif before.facingRight ~= facingRight then
                emu.log(string.format("f=%d slot %d TURN -> %s x=%d y=%d det=%02X var5=%d player x=%d scroll=%d",
                    frame, slot, facingRight == 1 and "R" or "L", x, y, detStat, var5, playerX, scrollX))
            end
            if (var5 & 63) == 0 and (detStat & 4) ~= 0 then
                emu.log(string.format("f=%d slot %d BEAT grounded x=%d facingRight=%d player x=%d",
                    frame, slot, x, facingRight, playerX))
            end
            if csv then
                csv:write(string.format("%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d\n",
                    frame, u8(A.Counter_1), u8(A.Player_HaltGame), scrollX, playerX, playerY,
                    s8(A.Player_XVel), s8(A.Player_YVel), u8(A.Player_InAir),
                    slot, state, u8(A.Objects_SpawnIdx + slot), x, y, s8(A.Objects_XVel + slot),
                    s8(A.Objects_YVel + slot), facingRight, var4, var5, u8(A.Objects_Timer + slot), detStat,
                    u8(A.Objects_XVelFrac + slot), u8(A.Objects_YVelFrac + slot)))
            end
            previous[slot] = { facingRight = facingRight }
        elseif before ~= nil then
            emu.log(string.format("f=%d slot %d GONE (state %d) player x=%d scroll=%d", frame, slot, state, playerX,
                scrollX))
            previous[slot] = nil
        end
    end
    if csv and frame % 60 == 0 then
        csv:flush()
    end
end

emu.addEventCallback(onEndFrame, emu.eventType.endFrame)
if emu.eventType.scriptEnded then
    emu.addEventCallback(function()
        if csv then
            csv:close()
            csv = nil
        end
    end, emu.eventType.scriptEnded)
end
emu.log("Tracing object id " .. string.format("$%02X", OBJECT_ID))
