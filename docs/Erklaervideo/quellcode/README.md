# Quellcode des Erklärvideos

Erzeugt `Wichtel_Wuerfel_Erklaervideo.mp4` (1080×1920, 30 fps, 71,4 s) vollständig per Code. Die App-Oberfläche wird mit Pillow nachgezeichnet: Kacheln, Avatare und Würfel entsprechen der App. Schriften und Icon werden direkt aus `app/src/main` geladen.

| Datei | Inhalt |
|---|---|
| `lib.py` | Grundformen: Schatten, Karten, Verläufe, Geschenk-Kachel, Avatar, Würfel, Tipp-Finger |
| `screens.py` | Handy-Rahmen, Überschriften, App-Bildschirme (Spieler anlegen, Spiel, Ergebnis) |
| `video.py` | 12 Szenen mit Zeitplan (`SCENES`), `frame(szene, bildnummer)` |
| `audio.py` | Tonspur: eigene Hintergrundmusik + App-Sounds (gleiche Synthese wie `Melody.java`) → `audio.wav` |
| `render.py` | rendert jede Szene als eigene MP4 nach `parts/` (2 Prozesse, ffmpeg/libx264) |
| `keyframes.py` | Kontaktbogen einzelner Bilder (`keyframes.jpg`) zum schnellen Prüfen |

## Erzeugen
Voraussetzungen: Python 3, Pillow, NumPy, ffmpeg.

```bash
cd docs/Erklaervideo/quellcode
python3 keyframes.py            # optional: Vorschau prüfen
python3 audio.py                # -> audio.wav
python3 render.py               # -> parts/NN_szene.mp4  (einzelne Szenen: python3 render.py turn pass)
ls parts/*.mp4 | grep -v tmp | sed "s/^/file '/;s/$/'/" > list.txt
ffmpeg -f concat -safe 0 -i list.txt -c copy video_only.mp4
ffmpeg -i video_only.mp4 -i audio.wav -map 0:v -map 1:a -c:v copy -c:a aac -b:a 192k -shortest -movflags +faststart Wichtel_Wuerfel_Erklaervideo.mp4
```

Namen der Beispielspieler: `PLAYERS` in `screens.py` (Dominik, Julian, Birgit, Beate, Christian, Melanie). Ersatznamen: Kirill, Reiner, Michelle, Florian, Jacqueline.
Bei geänderter Szenenlänge in `video.py` muss `audio.py` neu laufen, weil die Effekte an den Szenenstarts ausgerichtet sind.
