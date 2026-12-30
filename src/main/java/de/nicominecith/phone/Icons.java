package de.nicominecith.phone;

import java.util.Map;

/** Eigene 12x12-Pixel-Logos: '#' ist weiß, 'a' die Akzentfarbe, '.' durchsichtig. */
final class Icons {
    private record Icon(int color, int accent, String art) {}

    private static final Icon UNKNOWN = new Icon(0xFF55555F, 0xFFFFFFFF, "");

    private static final Map<String, Icon> ALL = Map.ofEntries(
        Map.entry("Würfel", new Icon(0xFFC0392B, 0xFFC0392B,
            "............|.##########.|.#aa####aa#.|.#aa####aa#.|.##########.|.####aa####.|.####aa####.|.##########.|.#aa####aa#.|.#aa####aa#.|.##########.|............")),
        Map.entry("Münzwurf", new Icon(0xFF2F6F5E, 0xFFFFD60A,
            "....aaaa....|..aaaaaaaa..|.aaaa##aaaa.|.aaa###aaaa.|aaaaa##aaaaa|aaaaa##aaaaa|aaaaa##aaaaa|aaaaa##aaaaa|.aaa####aaa.|.aaaaaaaaaa.|..aaaaaaaa..|....aaaa....")),
        Map.entry("Spielzeit", new Icon(0xFF4A3F8F, 0xFFFFD60A,
            "..########..|...#....#...|...#aaaa#...|....#aa#....|.....##.....|.....##.....|.....##.....|....#..#....|...#.aa.#...|...#aaaa#...|..########..|............")),
        Map.entry("Ping", new Icon(0xFF1F6F8B, 0xFF4CD964,
            "............|.........aa.|.........aa.|......##.aa.|......##.aa.|...##.##.aa.|...##.##.aa.|##.##.##.aa.|##.##.##.aa.|##.##.##.aa.|............|............")),
        Map.entry("Store", new Icon(0xFF2D6CDF, 0xFF2D6CDF,
            "....####....|...#....#...|...#....#...|.##########.|.##########.|.###a##a###.|.####aa####.|.##########.|.##########.|.##########.|..########..|............")),
        Map.entry("Telefon", new Icon(0xFF34A853, 0xFFFFFFFF,
            "............|.###........|.####.......|.####.......|..##........|..##........|...##.......|....##...##.|.....##.####|......######|........###.|............")),
        Map.entry("Nachrichten", new Icon(0xFF30B0C7, 0xFF30B0C7,
            "............|..########..|.##########.|############|##aa#aa#aa##|##aa#aa#aa##|############|.##########.|..########..|..###.......|..##........|............")),
        Map.entry("Notizen", new Icon(0xFFE0A800, 0xFFB08300,
            "..########..|..########..|..#aaaaaa#..|..########..|..#aaaaaa#..|..########..|..#aaaaaa#..|..########..|..#aaaa###..|..########..|..########..|............")),
        Map.entry("Rechner", new Icon(0xFF55555F, 0xFFFFA033,
            "..########..|..#aaaaaa#..|..#aaaaaa#..|..########..|..#.##.##a..|..########..|..#.##.##a..|..########..|..#.##.##a..|..########..|..########..|............")),
        Map.entry("Uhr", new Icon(0xFF1C1C24, 0xFFFF9F0A,
            "....####....|..########..|.####a#####.|.####a#####.|#####a######|#####a######|#####aaaa###|############|.##########.|.##########.|..########..|....####....")),
        Map.entry("Kalender", new Icon(0xFFD64541, 0xFFD64541,
            "..#......#..|.###....###.|############|############|#aaaaaaaaaa#|############|#a##a##a##a#|############|#a##a##..##.|############|############|............")),
        Map.entry("Wetter", new Icon(0xFF3A8DDE, 0xFFFFD60A,
            "........aa..|......aaaaaa|......aaaaaa|...####aaaa.|..######aa..|.########...|.##########.|############|############|.##########.|............|............")),
        Map.entry("Kompass", new Icon(0xFF8E5B3A, 0xFFFF5247,
            "....####....|..##....##..|.#.......a#.|.#.....aaa#.|#.....aaa..#|#....#aa...#|#...##a....#|#..###.....#|.#.##.....#.|.#........#.|..##....##..|....####....")),
        Map.entry("Twitch", new Icon(0xFF9146FF, 0xFF9146FF,
            "..##########|.###########|###aaaaaaa##|###aa#aa#a##|###aa#aa#a##|###aa#aa#a##|###aaaaaaa##|###aaaaaa##.|#########...|...###......|...##.......|............")),
        Map.entry("Wallpaper", new Icon(0xFF2E8B57, 0xFFFFD60A,
            "############|#..........#|#.aa.......#|#.aa.......#|#.....#....#|#....###...#|#..#.####..#|#.########.#|############|############|............|............")),
        Map.entry("Einstellungen", new Icon(0xFF6E6E7A, 0xFFFFFFFF,
            ".....##.....|..#..##..#..|.##########.|..########..|..###..###..|####....####|####....####|..###..###..|..########..|.##########.|..#..##..#..|.....##.....")),
        Map.entry("Paint", new Icon(0xFFE94F85, 0xFFFFE066,
            ".........##.|........###.|.......###..|......###...|.....###....|....###.....|...###......|..aaa.......|.aaaa.......|.aaaa.......|aaaa........|aaa.........")),
        Map.entry("Kamera", new Icon(0xFF526B83, 0xFF1C2B3A,
            "............|....####....|.##########.|############|####aaaa####|###aa..aa###|###a....a###|###aa..aa###|####aaaa####|############|.##########.|............")),
        Map.entry("Text", new Icon(0xFFC9A227, 0xFFFFFFFF,
            "############|############|....####....|....####....|....####....|....####....|....####....|....####....|....####....|....####....|...######...|............")),
        Map.entry("Tetris", new Icon(0xFF6A50C8, 0xFF4FE0D0,
            "............|............|####........|####........|############|############|....########|....########|....aaaa....|....aaaa....|............|............")),
        Map.entry("Nether", new Icon(0xFF6E1515, 0xFFB45CFF,
            "############|############|##aaaaaaaa##|##aaaaaaaa##|##aaaaaaaa##|##aaaaaaaa##|##aaaaaaaa##|##aaaaaaaa##|##aaaaaaaa##|##aaaaaaaa##|############|############")),
        Map.entry("Wegpunkte", new Icon(0xFFE0662F, 0xFFFFE0B0,
            "....####....|..########..|..###..###..|.###....###.|..###..###..|..########..|...######...|....####....|....####....|.....##.....|..aaaaaaaa..|............")),
        Map.entry("Werkzeug", new Icon(0xFF4A6FA5, 0xFFD9A066,
            "..######....|.########...|.###..####..|.##....####.|.....a..###.|....aaa..##.|...aaa......|..aaa.......|.aaa........|aaa.........|aa..........|............")),
        Map.entry("Block Runner", new Icon(0xFFB5651D, 0xFF6B3A0E,
            ".....##.....|.....##.....|....####....|..########..|.#..##...#..|....##......|...####.....|..##..##....|.##....#..aa|.#........aa|aaaaaaaaaaaa|aaaaaaaaaaaa")),
        Map.entry("Snake", new Icon(0xFF1E6B30, 0xFFFF5247,
            "............|..########..|..########..|..##........|..##........|..########..|..########..|........##..|........##..|..########..|..########aa|..........aa")),
        Map.entry("TicTacToe", new Icon(0xFF6A3D9A, 0xFFFFD60A,
            "...#....#...|a.a#....#...|.a.#....#...|a.a#....#...|############|...#.aa.#...|...#a..a#...|...#.aa.#...|############|...#....#a.a|...#....#.a.|...#....#a.a")),
        Map.entry("Memory", new Icon(0xFFC2457A, 0xFFFF9CC4,
            "#####..#####|#####..#aaa#|#aaa#..#aaa#|#aaa#..#####|#####..#####|............|............|#####..#####|#####..#aaa#|#aaa#..#aaa#|#aaa#..#####|#####..#####")),
        Map.entry("2048", new Icon(0xFFB8860B, 0xFF8A6200,
            "#####..#####|#####..#####|##a##..##a##|#####..#####|#####..#####|............|............|#####..#####|#####..#####|##a##..##a##|#####..#####|#####..#####")),
        Map.entry("Minensucher", new Icon(0xFF3F4A55, 0xFFFFA033,
            ".......aa...|......a.....|.....a......|....###.....|..#######...|.#########..|.##..######.|###..#######|############|.##########.|.#########..|...#####....")),
        Map.entry("Creeper-Klick", new Icon(0xFF3FA34D, 0xFF10240F,
            "............|.aaa....aaa.|.aaa....aaa.|.aaa....aaa.|....aaaa....|....aaaa....|..aaaaaaaa..|..aaaaaaaa..|..aaaaaaaa..|..aa....aa..|..aa....aa..|............")),
        Map.entry("Lichter aus", new Icon(0xFF2B2B55, 0xFFFFE066,
            "....aaaa....|..aaaaaaaa..|.aaaaaaaaaa.|.aaaaaaaaaa.|.aaaaaaaaaa.|..aaaaaaaa..|...aaaaaa...|....####....|....####....|....####....|.....##.....|............")),
        Map.entry("Zahlenraten", new Icon(0xFF007C89, 0xFFFFFFFF,
            "...######...|..########..|.###....###.|.###....###.|.......###..|......###...|.....###....|.....###....|............|.....###....|.....###....|............")),
        Map.entry("Reaktion", new Icon(0xFFC0392B, 0xFFFFFFFF,
            "......#####.|.....#####..|....#####...|...#####....|..#########.|.########...|.....####...|....####....|....###.....|...##.......|...#........|............")));

    static void draw(Ui u, String name, int x, int y, int px) {
        Icon icon = ALL.getOrDefault(name, UNKNOWN);
        int size = px * 8 + 8, inner = size - 8;
        u.round(x, y, size, size, icon.color);
        u.rect(x + 2, y + 1, size - 4, 1, 0x55FFFFFF);
        u.rect(x + 2, y + size - 2, size - 4, 1, 0x44000000);
        String[] rows = icon.art.split("\\|");
        if (rows.length != 12) return;
        for (int row = 0; row < 12; row++) {
            int top = y + 4 + row * inner / 12, height = y + 4 + (row + 1) * inner / 12 - top;
            // Gleiche Pixel nebeneinander als ein Rechteck zeichnen
            for (int col = 0, end; col < 12; col = end) {
                char c = rows[row].charAt(col);
                for (end = col + 1; end < 12 && rows[row].charAt(end) == c; end++) { }
                if (c == '.') continue;
                int left = x + 4 + col * inner / 12;
                u.rect(left, top, x + 4 + end * inner / 12 - left, height, c == 'a' ? icon.accent : 0xFFFFFFFF);
            }
        }
    }
}
