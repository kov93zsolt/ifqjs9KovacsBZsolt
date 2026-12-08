package hu.domparse.ifqjs9;

import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Adatlekérdezés: lekérdezések az XMLIFQJS9.xml példányaiból, kizárólag DOM
 * metódusokkal (getElementsByTagName, getAttribute, getTextContent) - xPath nélkül.
 *
 * @author Kovács Bence Zsolt (IFQJS9)
 */
public class DomQueryIFQJS9 {

    private static final String XML_FILE = "XMLIFQJS9.xml";
    private static PrintStream out;

    public static void main(String[] args) {
        try {
            out = new PrintStream(System.out, true, StandardCharsets.UTF_8);

            // DOM fa felépítése
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File(XML_FILE));
            doc.getDocumentElement().normalize();

            query1KonyvekSzerzovel(doc);
            query2KonyvtarDolgozoi(doc, "K1");
            query3LejartKolcsonzesek(doc, LocalDate.now());
            query4AtlagFizetes(doc);
            query5TobbEmailesOlvasok(doc);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Segédfüggvény: egy elem adott nevű első gyerekelemének szövege ("" ha nincs). */
    private static String child(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() > 0 ? list.item(0).getTextContent().trim() : "";
    }

    /** Segédfüggvény: összetett név (vezeteknev + keresztnev) összefűzése. */
    private static String teljesNev(Element e) {
        return child(e, "vezeteknev") + " " + child(e, "keresztnev");
    }

    /** 1. lekérdezés: az összes könyv címe, kiadási éve és szerzőjének neve (Könyv -> Szerző kapcsolat). */
    private static void query1KonyvekSzerzovel(Document doc) {
        out.println("=== 1. lekérdezés: Könyvek és szerzőik ===");

        // Szerzők betöltése azonosító szerint (szerzoID -> név)
        Map<String, String> szerzok = new HashMap<>();
        NodeList szerzoList = doc.getElementsByTagName("Szerzo");
        for (int i = 0; i < szerzoList.getLength(); i++) {
            Element sz = (Element) szerzoList.item(i);
            szerzok.put(sz.getAttribute("szerzoID"), teljesNev(sz));
        }

        // Könyvek bejárása, a szerzoRef idegen kulcs feloldása
        NodeList konyvek = doc.getElementsByTagName("Konyv");
        for (int i = 0; i < konyvek.getLength(); i++) {
            Element k = (Element) konyvek.item(i);
            out.printf("  %-18s (%s) - %s%n", child(k, "cim"), child(k, "kiadasEve"),
                    szerzok.get(k.getAttribute("szerzoRef")));
        }
        out.println();
    }

    /** 2. lekérdezés: egy adott könyvtár (konyvtarID) dolgozói a beosztásukkal. */
    private static void query2KonyvtarDolgozoi(Document doc, String konyvtarID) {
        // A könyvtár nevének megkeresése
        String nev = "";
        NodeList konyvtarak = doc.getElementsByTagName("Konyvtar");
        for (int i = 0; i < konyvtarak.getLength(); i++) {
            Element kt = (Element) konyvtarak.item(i);
            if (kt.getAttribute("konyvtarID").equals(konyvtarID)) {
                nev = child(kt, "nev");
            }
        }
        out.println("=== 2. lekérdezés: A(z) " + nev + " (" + konyvtarID + ") könyvtárosai ===");

        NodeList dolgozok = doc.getElementsByTagName("Konyvtaros");
        for (int i = 0; i < dolgozok.getLength(); i++) {
            Element d = (Element) dolgozok.item(i);
            // szűrés az idegen kulcs alapján
            if (d.getAttribute("konyvtarRef").equals(konyvtarID)) {
                out.printf("  %-15s %s%n", child(d, "nev"), child(d, "beosztas"));
            }
        }
        out.println();
    }

    /** 3. lekérdezés: lejárt határidejű, még vissza nem hozott kölcsönzések (olvasó + könyv neve). */
    private static void query3LejartKolcsonzesek(Document doc, LocalDate ma) {
        out.println("=== 3. lekérdezés: Lejárt, vissza nem hozott kölcsönzések (" + ma + ") ===");

        // Olvasók és könyvek azonosító szerinti feloldó táblái
        Map<String, String> olvasok = new HashMap<>();
        NodeList ol = doc.getElementsByTagName("Olvaso");
        for (int i = 0; i < ol.getLength(); i++) {
            Element o = (Element) ol.item(i);
            olvasok.put(o.getAttribute("olvasoID"), teljesNev(o));
        }
        Map<String, String> konyvek = new HashMap<>();
        NodeList ko = doc.getElementsByTagName("Konyv");
        for (int i = 0; i < ko.getLength(); i++) {
            Element k = (Element) ko.item(i);
            konyvek.put(k.getAttribute("konyvID"), child(k, "cim"));
        }

        int db = 0;
        NodeList kolcs = doc.getElementsByTagName("Kolcsonzes");
        for (int i = 0; i < kolcs.getLength(); i++) {
            Element k = (Element) kolcs.item(i);
            boolean visszahozva = k.getElementsByTagName("visszahozasDatum").getLength() > 0;
            LocalDate hatarido = LocalDate.parse(child(k, "hatarido"));
            if (!visszahozva && hatarido.isBefore(ma)) {
                db++;
                out.printf("  %s - \"%s\" (határidő: %s)%n", olvasok.get(k.getAttribute("olvasoRef")),
                        konyvek.get(k.getAttribute("konyvRef")), hatarido);
            }
        }
        if (db == 0) {
            out.println("  Nincs lejárt kölcsönzés.");
        }
        out.println();
    }

    /** 4. lekérdezés: a könyvtárosok átlagfizetése, valamint a legmagasabb fizetésű dolgozó. */
    private static void query4AtlagFizetes(Document doc) {
        out.println("=== 4. lekérdezés: Könyvtárosok fizetése ===");
        NodeList dolgozok = doc.getElementsByTagName("Konyvtaros");
        long osszeg = 0, max = -1;
        String maxNev = "";
        for (int i = 0; i < dolgozok.getLength(); i++) {
            Element d = (Element) dolgozok.item(i);
            long fiz = Long.parseLong(child(d, "fizetes"));
            osszeg += fiz;
            if (fiz > max) {
                max = fiz;
                maxNev = child(d, "nev");
            }
        }
        out.printf("  Átlagfizetés: %.0f Ft%n", (double) osszeg / dolgozok.getLength());
        out.printf("  Legmagasabb fizetés: %s (%d Ft)%n%n", maxNev, max);
    }

    /** 5. lekérdezés: olvasók, akiknek egynél több e-mail címük van (többértékű tulajdonság). */
    private static void query5TobbEmailesOlvasok(Document doc) {
        out.println("=== 5. lekérdezés: Több e-mail címmel rendelkező olvasók ===");
        NodeList olvasok = doc.getElementsByTagName("Olvaso");
        for (int i = 0; i < olvasok.getLength(); i++) {
            Element o = (Element) olvasok.item(i);
            NodeList emailek = o.getElementsByTagName("email");
            if (emailek.getLength() > 1) {
                out.print("  " + teljesNev(o) + ":");
                for (int j = 0; j < emailek.getLength(); j++) {
                    out.print(" " + emailek.item(j).getTextContent().trim());
                }
                out.println();
            }
        }
        out.println();
    }
}
