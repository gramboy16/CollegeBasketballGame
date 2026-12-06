package com.program.player;

import java.util.List;

public final class NameCorpus {

    public static final List<String> FIRST = List.of(
            "Mara", "Ellis", "Priya", "Calvin", "Nia", "Hugo", "Selah", "Oscar",
            "Imani", "Felix", "Adele", "Rowan", "Sable", "Theo", "Amara", "Levi",
            "Noor", "Silas", "Hana", "Ezra", "Willa", "Nico", "Amina", "Jonah",
            "Freya", "Idris", "Lila", "Cassian", "June", "Omar", "Nell", "Soren",
            "Yara", "Beck", "Ines", "Arlo", "Meera", "Pia", "Callum", "Zora",
            "Helen", "Rafi", "Cleo", "Malik", "Esme", "Tomas", "Anika", "Jude",
            "Vera", "Kofi", "Iris", "Dario", "Naomi", "Petra", "Samir", "Ruth",
            "Leona", "Asa", "Maren", "Ivo", "Sana", "Conrad", "Aya", "Gideon"
    );

    public static final List<String> LAST = List.of(
            "Adler", "Bright", "Calder", "Dunn", "Ellison", "Farrow", "Greer", "Holt",
            "Ivers", "Jensen", "Keene", "Lowell", "Marlow", "Nygaard", "Okoye", "Pell",
            "Quill", "Ramsey", "Sato", "Tully", "Underwood", "Voss", "Whitaker", "Yoon",
            "Ashby", "Bello", "Crowe", "Dalton", "Ekwueme", "Frost", "Gallo", "Haddad",
            "Ishikawa", "Joyner", "Kline", "Lang", "Moreau", "Nash", "Osman", "Pruitt",
            "Rahman", "Shore", "Tessier", "Ueda", "Vale", "Ward", "Xu", "Yates",
            "Abebe", "Berg", "Cho", "Diaz", "Engel", "Foss", "Gupta", "Hassan",
            "Ibarra", "Jung", "Kaur", "Lind", "Mwangi", "Novak", "Osei", "Paredes"
    );

    private NameCorpus() {
    }

    static {
        if (FIRST.size() < 32 || LAST.size() < 32) {
            throw new IllegalStateException("name corpus is too small");
        }
        if (FIRST.stream().distinct().count() != FIRST.size()) {
            throw new IllegalStateException("duplicate first name");
        }
        if (LAST.stream().distinct().count() != LAST.size()) {
            throw new IllegalStateException("duplicate last name");
        }
    }
}
