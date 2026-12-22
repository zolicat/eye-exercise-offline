from pathlib import Path
import json, wave, struct, shutil, sys
dest = Path(sys.argv[1])
dest.mkdir(parents=True, exist_ok=True)
for source in Path('assets').glob('*.png'):
    shutil.copyfile(source, dest/source.name)
meta = Path("assets/audio/voice-packs.js").read_text().split('=',1)[1].strip().rstrip(';')
clips = json.loads(meta)['qwen']['clips']
with open(dest/'voice.bin','wb') as out:
    for i in range(21):
        name='preview' if i==20 else 'clip-%02d'%i
        f=Path('assets/audio/qwen-approved')/(name+'.wav')
        [seconds]=[c['duration'] for c in clips.values() if c['src']==str(f)]
        with wave.open(str(f),'rb') as w:
            assert (w.getnchannels(),w.getsampwidth(),w.getframerate())==(1,2,24000)
            n=w.getnframes()
            assert abs(n/24000-seconds)<0.01
            frames=w.readframes(n)
            assert len(frames)==n*2
            out.write(struct.pack('>i',n))
            out.write(frames)
