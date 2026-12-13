"""Render a sequence of NES square-channel notes to an Ogg Vorbis file, levelled against a recording.

A note is a timer period (the 11-bit value written to the square channel's timer, $4002/$4003) held for a number
of 60.0988 Hz frames. Each note restarts the waveform, as a write to $4003 does. The pulse is band-limited (its
harmonics below 14 kHz), then goes through the NES output's two first-order high-pass filters (90 Hz and 440 Hz).

The level comes from a reference: --reference-ogg is a recording of another sound made the same way (same channel,
duty and volume), and --reference-notes its notes. The reference notes are rendered, and the gain that brings their
RMS to the recording's sounding part is applied to the output. The output gets the recording's lead-in (the silence
before its first sample above 5% of its peak), so both start alike.

Needs: pip install numpy soundfile

Usage:
    python audio/render_square_notes.py --notes 6A:5,5F:5,47:7 --out PATH.ogg
        --reference-ogg ../src/main/resources/sound/effects/move_cursor.ogg --reference-notes 2A:5,23:10
"""
import argparse
import pathlib
import sys

import numpy as np
import soundfile

CPU_HZ = 1789773
FRAME_HZ = 60.0988
RATE = 44100
LOW_PASS_HZ = 14000
HIGH_PASS_HZ = (90, 440)
TAIL_MS = 30
WRITE_BLOCK_FRAMES = 4096


def parse_notes(text):
    """'6A:5,5F:5' -> [(106, 5), (95, 5)]; periods are hex, frame counts decimal."""
    notes = []
    for item in text.split(','):
        period, frames = item.split(':')
        notes.append((int(period, 16), int(frames)))
    return notes


def square(frequency, samples, duty):
    """A band-limited pulse wave of the given duty (0.125, 0.25, 0.5, 0.75), starting at phase 0."""
    t = np.arange(samples) / RATE
    wave = np.full(samples, duty - 0.5)
    harmonic = 1
    while harmonic * frequency < LOW_PASS_HZ:
        coefficient = 2 * np.sin(np.pi * harmonic * duty) / (np.pi * harmonic)
        wave += coefficient * np.cos(2 * np.pi * harmonic * frequency * t - np.pi * harmonic * duty)
        harmonic += 1
    return wave


def high_pass(samples, cutoff):
    rc = 1 / (2 * np.pi * cutoff)
    alpha = rc / (rc + 1 / RATE)
    out = np.zeros_like(samples)
    previous_in = 0.0
    previous_out = 0.0
    for index, value in enumerate(samples):
        previous_out = alpha * (previous_out + value - previous_in)
        previous_in = value
        out[index] = previous_out
    return out


def render(notes, duty):
    pieces = []
    for period, frames in notes:
        frequency = CPU_HZ / (16 * (period + 1))
        pieces.append(square(frequency, int(round(frames * RATE / FRAME_HZ)), duty))
    pieces.append(np.zeros(int(RATE * TAIL_MS / 1000)))
    signal = np.concatenate(pieces)
    for cutoff in HIGH_PASS_HZ:
        signal = high_pass(signal, cutoff)
    return signal


def rms(samples):
    return float(np.sqrt(np.mean(samples ** 2)))


def sounding_part(mono):
    peak = np.abs(mono).max()
    active = np.where(np.abs(mono) > peak * 0.05)[0]
    return active[0], active[-1] + 1


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--notes', required=True, help='PERIOD:FRAMES,... (period in hex)')
    parser.add_argument('--out', required=True, help='The .ogg to write')
    parser.add_argument('--reference-ogg', required=True, help='A recording of a sound made the same way')
    parser.add_argument('--reference-notes', required=True, help="The recording's notes, PERIOD:FRAMES,...")
    parser.add_argument('--duty', type=float, default=0.5, help='0.125, 0.25, 0.5 or 0.75')
    parser.add_argument('--force', action='store_true', help='Overwrite an existing output')
    args = parser.parse_args()

    out = pathlib.Path(args.out)
    if out.exists() and not args.force:
        sys.exit(f'{out} exists; pass --force to overwrite it')

    recording, recording_rate = soundfile.read(args.reference_ogg, always_2d=True)
    if recording_rate != RATE:
        sys.exit(f'The reference is {recording_rate} Hz; only {RATE} Hz is supported')
    mono = recording.mean(axis=1)
    start, end = sounding_part(mono)
    reference = render(parse_notes(args.reference_notes), args.duty)
    reference_start, reference_end = sounding_part(reference)
    gain = rms(mono[start:end]) / rms(reference[reference_start:reference_end])

    signal = np.concatenate([np.zeros(start), render(parse_notes(args.notes), args.duty) * gain])
    stereo = np.column_stack([signal, signal]).astype(np.float32)
    with soundfile.SoundFile(out, 'w', RATE, 2, format='OGG', subtype='VORBIS') as file:
        for offset in range(0, len(stereo), WRITE_BLOCK_FRAMES):
            file.write(stereo[offset:offset + WRITE_BLOCK_FRAMES])

    peak = np.abs(signal).max()
    print(f'gain {20 * np.log10(gain):+.2f} dB from {args.reference_ogg}, lead-in {start / RATE * 1000:.1f} ms')
    print(f'wrote {out}: {len(signal) / RATE * 1000:.1f} ms, peak {20 * np.log10(peak):.2f} dBFS')


if __name__ == '__main__':
    main()
