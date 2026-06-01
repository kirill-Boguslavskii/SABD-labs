import java.nio.file.Files;
import java.nio.file.Path;

public class Obfuskator {

    // обычный алфавит и тот же алфавит, но перемешанный (62 символа)
    static String ishodnyjAlfavit =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    static String peremeshannyjAlfavit =
            "4VTQSLfh89UJXynktDd0E2KqWzeYAuZ5cpaxMjsmg3Nw7CblFi1rG6IOPRvBHo";

    public static void main(String[] args) {

        // режим проверки: java Obfuskator test
        if (args.length == 1 && args[0].equals("test")) {
            proverka();
            return;
        }

        // ожидаем три слова: режим, входной файл, выходной файл
        if (args.length != 3) {
            System.out.println("Использование:");
            System.out.println("  java Obfuskator obfuscate   input.xml      obfuscated.xml");
            System.out.println("  java Obfuskator deobfuscate obfuscated.xml restored.xml");
            return;
        }

        String rezhim = args[0];
        String vhodnojFajl = args[1];
        String vyhodnojFajl = args[2];

        boolean shifrovat;
        if (rezhim.equals("obfuscate")) {
            shifrovat = true;
        } else if (rezhim.equals("deobfuscate")) {
            shifrovat = false;
        } else {
            System.out.println("Неизвестный режим: " + rezhim);
            return;
        }

        try {
            String soderzhimoe = Files.readString(Path.of(vhodnojFajl));
            String rezultat = obrabotatXml(soderzhimoe, shifrovat);
            Files.writeString(Path.of(vyhodnojFajl), rezultat);
            System.out.println("Gotovo: " + vhodnojFajl + " -> " + vyhodnojFajl);
        } catch (Exception oshibka) {
            System.out.println("Oshibka: " + oshibka.getMessage());
        }
    }

    // заменяет ОДИН символ по таблице; чего нет в алфавите - оставляет как есть
    static char zamenitSimvol(char simvol, boolean shifrovat) {
        String otkuda = shifrovat ? ishodnyjAlfavit : peremeshannyjAlfavit;
        String kuda = shifrovat ? peremeshannyjAlfavit : ishodnyjAlfavit;
        int indeks = otkuda.indexOf(simvol);
        if (indeks == -1) {
            return simvol;
        }
        return kuda.charAt(indeks);
    }

    // идёт по всему тексту: данные (между тегами и в кавычках) шифрует, теги не трогает
    static String obrabotatXml(String tekst, boolean shifrovat) {
        StringBuilder rezultat = new StringBuilder();
        boolean vnutriTega = false;
        boolean vnutriKavychek = false;

        for (int i = 0; i < tekst.length(); i++) {
            char simvol = tekst.charAt(i);

            if (simvol == '<') {
                vnutriTega = true;
                rezultat.append(simvol);
            } else if (simvol == '>') {
                vnutriTega = false;
                rezultat.append(simvol);
            } else if (simvol == '"') {
                vnutriKavychek = !vnutriKavychek;
                rezultat.append(simvol);
            } else {
                boolean etoDannye = !vnutriTega || vnutriKavychek;
                if (etoDannye) {
                    rezultat.append(zamenitSimvol(simvol, shifrovat));
                } else {
                    rezultat.append(simvol);
                }
            }
        }
        return rezultat.toString();
    }

    // простая проверка: шифруем, расшифровываем и сверяем с оригиналом
    static void proverka() {
        String original = "<a id=\"111\"><b>Lokesh</b></a>";
        String zashifrovano = obrabotatXml(original, true);
        String rasshifrovano = obrabotatXml(zashifrovano, false);

        boolean vosstanovleno = rasshifrovano.equals(original);
        boolean dannyeSkryty = !zashifrovano.contains("Lokesh");
        boolean tegiCely = zashifrovano.contains("<b>") && zashifrovano.contains("id=");

        System.out.println("Vosstanovlenie sovpalo s originalom: " + vosstanovleno);
        System.out.println("Dannye skryty (net 'Lokesh'):        " + dannyeSkryty);
        System.out.println("Tegi sohraneny:                      " + tegiCely);
        if (vosstanovleno && dannyeSkryty && tegiCely) {
            System.out.println(">>> VSE PROVERKI PROYDENY");
        } else {
            System.out.println(">>> EST OSHIBKA");
        }
    }
}
