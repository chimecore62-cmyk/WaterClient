# WaterLyrics (Minecraft 1.16.5, Forge)

Плеер, строка песни в ватермарке и 3D-текст в воздухе.

## Файлы
- песни (.mp3 .ogg .wav): `.minecraft/config/myclient/music/` или папка Download телефона
- текст (.lrc): `.minecraft/config/myclient/lyrics/`, имя как у песни (`song.mp3` -> `song.lrc`)

Формат: `[00:12.50] Текст строки`

## Текст без готового .lrc
Скопируй текст песни, в меню «Музыка» выбери песню, нажми «Вставить текст», потом «Тапы: тайминг»
и жми «СЕЙЧАС!» в начале каждой строки.

## Управление
Кнопка «Музыка» в меню паузы. Открытый чат: нажатия по `<<  ||  >>` на виджете.
Клавиши: правый Shift, Num4, Num5, Num6.

## Свой ModuleManager
Зарегистрируй `MusicPlayerModule`, `WatermarkLyricsModule(music)`, `Lyrics3DModule(music)` и вызывай
`onTick`, `onRenderHud`, `onRenderWorld` у включённых. Если своя ватермарка уже есть:
`watermark.drawOwnPlate = false;` и `watermark.drawLyricLine(ms, x, y, 170)` внутри неё.
