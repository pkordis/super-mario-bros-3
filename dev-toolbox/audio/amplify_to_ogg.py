"""Amplify a WAV to the loudness of level_start.ogg and write it as an Ogg Vorbis file next to the input.

Loudness is integrated loudness (ITU-R BS.1770, LUFS), which follows perceived volume, unlike the peak level that
Audacity's Amplify works on. The target, -17.6 LUFS, is what level_start.ogg measures.

If the gain would push peaks past the ceiling (-1 dBFS, headroom for the Vorbis encoder's overshoot), a soft knee
starting 2 dB below the ceiling rounds them off. Only the loudest few milliseconds are touched, so the loudness stays
on target. The sample rate and channel count of the input are kept.

Needs: pip install numpy soundfile pyloudnorm

Usage:
    python audio/amplify_to_ogg.py PATH.wav [--force]
"""
import argparse
import pathlib
import sys

import numpy as np
import pyloudnorm
import soundfile

TARGET_LUFS = -17.6
CEILING_DBFS = -1.0
KNEE_DBFS = -3.0
WRITE_BLOCK_FRAMES = 4096


def db_to_linear(db):
    return 10 ** (db / 20)


def linear_to_db(value):
    return 20 * np.log10(max(value, 1e-12))


def soft_limit(samples, knee, ceiling):
    """Leave samples below the knee alone; squash the rest smoothly so none exceeds the ceiling."""
    magnitude = np.abs(samples)
    over = magnitude > knee
    span = ceiling - knee
    limited = magnitude.copy()
    limited[over] = knee + span * np.tanh((magnitude[over] - knee) / span)
    return np.sign(samples) * limited, int(over.sum())


def measure_loudness(meter, samples, rate):
    """Integrated loudness, also for a clip shorter than the meter's 400 ms block.

    A short clip is measured repeated end to end until it fills a block: the loop has the clip's own loudness.
    Padding it with silence instead would read it quieter and over-amplify it.
    """
    block_frames = int(np.ceil(meter.block_size * rate))
    if len(samples) < block_frames:
        samples = np.tile(samples, (block_frames // len(samples) + 1, 1))
    return meter.integrated_loudness(samples)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('wav', type=pathlib.Path, help='WAV file to amplify')
    parser.add_argument('--force', action='store_true', help='Overwrite the .ogg if it already exists')
    args = parser.parse_args()

    source = args.wav
    target = source.with_suffix('.ogg')
    if target.exists() and not args.force:
        sys.exit(f'{target} already exists; pass --force to overwrite it')

    samples, rate = soundfile.read(source, dtype='float64', always_2d=True)
    if len(samples) == 0:
        sys.exit(f'{source} has no audio; nothing to amplify')
    meter = pyloudnorm.Meter(rate)
    loudness = measure_loudness(meter, samples, rate)
    if not np.isfinite(loudness):
        sys.exit(f'{source} is silent; nothing to amplify')

    gain_db = TARGET_LUFS - loudness
    amplified = samples * db_to_linear(gain_db)
    peak_before_limit = np.abs(amplified).max()
    limited, touched = soft_limit(amplified, db_to_linear(KNEE_DBFS), db_to_linear(CEILING_DBFS))

    # libsndfile's Vorbis encoder crashes on one large write, so feed it in blocks.
    with soundfile.SoundFile(target, 'w', rate, limited.shape[1], format='OGG', subtype='VORBIS') as output:
        for start in range(0, len(limited), WRITE_BLOCK_FRAMES):
            output.write(limited[start:start + WRITE_BLOCK_FRAMES])

    written, _ = soundfile.read(target, dtype='float64', always_2d=True)
    print(f'{source.name}: {loudness:.2f} LUFS, peak {linear_to_db(np.abs(samples).max()):.2f} dBFS')
    print(f'gain: {gain_db:+.2f} dB ({db_to_linear(gain_db):.3f}x)')
    if peak_before_limit > db_to_linear(KNEE_DBFS):
        print(f'peaks would reach {linear_to_db(peak_before_limit):+.2f} dBFS; soft-limited {touched} samples '
              f'({touched / rate / samples.shape[1] * 1000:.1f} ms per channel)')
    print(f'{target.name}: {measure_loudness(meter, written, rate):.2f} LUFS (target {TARGET_LUFS}), '
          f'peak {linear_to_db(np.abs(written).max()):.2f} dBFS, {rate} Hz, {samples.shape[1]} channel(s)')


if __name__ == '__main__':
    main()
