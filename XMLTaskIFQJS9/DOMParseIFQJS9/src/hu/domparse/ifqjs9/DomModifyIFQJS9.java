package hu.domparse.ifqjs9;

import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Adatmódosítás: módosítások a betöltött DOM fán (szövegtartalom, attribútum,
 * új elem beszúrása), majd a módosított dokumentum kiírása a konzolra és
 * mentése az XMLIFQJS9_modified.xml fájlba. Az eredeti fájl változatlan marad.
 *
 * @author Kovács Bence Zsolt (IFQJS9)
 */
public class DomModifyIFQJS9 {

    private static final String XML_FILE = "XMLIFQJS9.xml";
    private static final String OUT_FILE = "XMLIFQJS9_modified.xml";
    private static PrintStream out;

    public static void main(String[] args) {
        try {
            out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File(XML_FILE));
            doc.getDocumentElement().normalize();

            modify1FizetesEmeles(doc, "D2", 10);
            modify2Visszahozas(doc, "O1", "KO2", "2026-12-08");
            modify3JegyHosszabbitas(doc, "J2", 1);
            modify4UjTelefonszam(doc, "K2", "+36-46-565-112");
            modify5OlvasoAtiratkozas(doc, "O3", "K1");

            // A formázó (csak whitespace) szöveg csomópontok eltávolítása, hogy a
            // Transformer egységes behúzással írhassa ki a dokumentumot
            removeWhitespace(doc.getDocumentElement());

            // A módosított dokumentum kiírása a konzolra és fájlba
            out.println("\n=== A módosított dokumentum ===");
            Transformer t = TransformerFactory.newInstance().newTransformer();
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            t.setOutputProperty(OutputKeys.INDENT, "yes");
            t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");
            doc.setXmlStandalone(true);
            t.transform(new DOMSource(doc), new StreamResult(out));
            t.transform(new DOMSource(doc), new StreamResult(new File(OUT_FILE)));
            out.println("\nMentve: " + OUT_FILE);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Rekurzívan törli a csak whitespace-t tartalmazó szöveg csomópontokat. */
    private static void removeWhitespace(Node node) {
        NodeList children = node.getChildNodes();
        for (int i = children.getLength() - 1; i >= 0; i--) {
            Node c = children.item(i);
            if (c.getNodeType() == Node.TEXT_NODE && c.getNodeValue().trim().isEmpty()) {
                node.removeChild(c);
            } else if (c.getNodeType() == Node.ELEMENT_NODE) {
                removeWhitespace(c);
            }
        }
    }

    /** Elem keresése tag-név és azonosító attribútum alapján (xPath nélkül). */
    private static Element findById(Document doc, String tag, String attr, String value) {
        NodeList list = doc.getElementsByTagName(tag);
        for (int i = 0; i < list.getLength(); i++) {
            Element e = (Element) list.item(i);
            if (e.getAttribute(attr).equals(value)) {
                return e;
            }
        }
        return null;
    }

    /** Egy elem adott nevű első gyerekeleme. */
    private static Element child(Element parent, String tag) {
        return (Element) parent.getElementsByTagName(tag).item(0);
    }

    /** 1. módosítás: egy könyvtáros fizetésének emelése adott százalékkal (szövegtartalom módosítása). */
    private static void modify1FizetesEmeles(Document doc, String id, int szazalek) {
        Element d = findById(doc, "Konyvtaros", "konyvtarosID", id);
        Element fizetes = child(d, "fizetes");
        long regi = Long.parseLong(fizetes.getTextContent().trim());
        long uj = Math.round(regi * (1 + szazalek / 100.0));
        fizetes.setTextContent(String.valueOf(uj));
        out.printf("1. %s fizetése: %d Ft -> %d Ft (+%d%%)%n", child(d, "nev").getTextContent(), regi, uj, szazalek);
    }

    /** 2. módosítás: kölcsönzés lezárása - új visszahozasDatum elem beszúrása a megfelelő helyre. */
    private static void modify2Visszahozas(Document doc, String olvaso, String konyv, String datum) {
        NodeList list = doc.getElementsByTagName("Kolcsonzes");
        for (int i = 0; i < list.getLength(); i++) {
            Element k = (Element) list.item(i);
            boolean nyitott = k.getElementsByTagName("visszahozasDatum").getLength() == 0;
            if (k.getAttribute("olvasoRef").equals(olvaso) && k.getAttribute("konyvRef").equals(konyv) && nyitott) {
                Element vissza = doc.createElement("visszahozasDatum");
                vissza.setTextContent(datum);
                // a séma szerinti sorrend: hatarido után, hosszabbitasokSzama előtt
                k.insertBefore(vissza, child(k, "hosszabbitasokSzama"));
                out.println("2. Kölcsönzés (" + olvaso + ", " + konyv + ") lezárva, visszahozás: " + datum);
            }
        }
    }

    /** 3. módosítás: olvasójegy lejáratának meghosszabbítása adott évvel. */
    private static void modify3JegyHosszabbitas(Document doc, String jegyID, int ev) {
        Element j = findById(doc, "Olvasojegy", "jegyID", jegyID);
        Element lejarat = child(j, "lejaratDatum");
        LocalDate regi = LocalDate.parse(lejarat.getTextContent().trim());
        lejarat.setTextContent(regi.plusYears(ev).toString());
        out.println("3. " + jegyID + " olvasójegy lejárata: " + regi + " -> " + lejarat.getTextContent());
    }

    /** 4. módosítás: új telefonszám (többértékű tulajdonság) hozzáadása egy könyvtárhoz. */
    private static void modify4UjTelefonszam(Document doc, String konyvtarID, String szam) {
        Element kt = findById(doc, "Konyvtar", "konyvtarID", konyvtarID);
        Element tel = doc.createElement("telefonszam");
        tel.setTextContent(szam);
        // az utolsó meglévő telefonszám után szúrjuk be (= alapitasEve elé)
        Node alapitas = child(kt, "alapitasEve");
        kt.insertBefore(tel, alapitas);
        out.println("4. " + konyvtarID + " könyvtár új telefonszáma: " + szam);
    }

    /** 5. módosítás: olvasó átiratkozása másik könyvtárba (idegen kulcs attribútum módosítása). */
    private static void modify5OlvasoAtiratkozas(Document doc, String olvasoID, String ujKonyvtar) {
        Element o = findById(doc, "Olvaso", "olvasoID", olvasoID);
        String regi = o.getAttribute("konyvtarRef");
        o.setAttribute("konyvtarRef", ujKonyvtar);
        out.println("5. " + olvasoID + " olvasó könyvtára: " + regi + " -> " + ujKonyvtar);
    }
}
