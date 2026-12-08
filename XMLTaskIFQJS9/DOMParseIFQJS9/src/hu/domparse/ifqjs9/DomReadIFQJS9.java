package hu.domparse.ifqjs9;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Adatolvasás: az XMLIFQJS9.xml teljes beolvasása DOM-mal, majd kiírása
 * blokkos (behúzásos) formában a konzolra és az XMLIFQJS9_read.xml fájlba.
 *
 * @author Kovács Bence Zsolt (IFQJS9)
 */
public class DomReadIFQJS9 {

    private static final String XML_FILE = "XMLIFQJS9.xml";
    private static final String OUT_FILE = "XMLIFQJS9_read.xml";

    public static void main(String[] args) {
        try {
            // 1. DOM fa felépítése a fájlból
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new File(XML_FILE));

            // Szomszédos szöveg csomópontok összevonása, üres szöveg csomópontok rendezése
            doc.getDocumentElement().normalize();

            // 2. Kimenet: konzol és fájl egyszerre
            PrintWriter console = new PrintWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8), true);
            try (PrintWriter file = new PrintWriter(
                    new OutputStreamWriter(new FileOutputStream(OUT_FILE), StandardCharsets.UTF_8))) {

                String header = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";
                console.println(header);
                file.println(header);

                // 3. A dokumentum legfelső szintű csomópontjainak (megjegyzés, gyökérelem)
                //    rekurzív bejárása
                NodeList top = doc.getChildNodes();
                for (int i = 0; i < top.getLength(); i++) {
                    printNode(top.item(i), 0, console, file);
                }
            }
            console.println();
            console.println("A dokumentum mentve: " + OUT_FILE);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Egy csomópont rekurzív kiírása. Az elemek a mélységnek megfelelő
     * behúzással, attribútumaikkal együtt jelennek meg; a megjegyzések is
     * kiírásra kerülnek, az üres (csak whitespace) szöveg csomópontok nem.
     */
    private static void printNode(Node node, int depth, PrintWriter out1, PrintWriter out2) {
        String indent = "    ".repeat(depth);

        switch (node.getNodeType()) {
            case Node.ELEMENT_NODE: {
                Element element = (Element) node;
                StringBuilder sb = new StringBuilder(indent).append('<').append(element.getTagName());

                // Attribútumok kiírása
                NamedNodeMap attrs = element.getAttributes();
                for (int i = 0; i < attrs.getLength(); i++) {
                    Node a = attrs.item(i);
                    // a sémahivatkozást (xsi) is kiírjuk, hogy a fájl validálható maradjon
                    sb.append(' ').append(a.getNodeName()).append("=\"").append(a.getNodeValue()).append('"');
                }

                NodeList children = element.getChildNodes();
                // Levélelem: csak szöveget tartalmaz -> egy sorban írjuk ki
                if (isTextOnly(element)) {
                    sb.append('>').append(element.getTextContent().trim())
                      .append("</").append(element.getTagName()).append('>');
                    println(sb.toString(), out1, out2);
                } else {
                    // Összetett elem: nyitó tag, gyerekek blokkban, záró tag
                    sb.append('>');
                    println(sb.toString(), out1, out2);
                    for (int i = 0; i < children.getLength(); i++) {
                        printNode(children.item(i), depth + 1, out1, out2);
                    }
                    println(indent + "</" + element.getTagName() + ">", out1, out2);
                }
                break;
            }
            case Node.COMMENT_NODE:
                println(indent + "<!--" + node.getNodeValue() + "-->", out1, out2);
                break;
            case Node.TEXT_NODE:
                // csak a nem üres szöveget írjuk ki (a formázó whitespace-t nem)
                String text = node.getNodeValue().trim();
                if (!text.isEmpty()) {
                    println(indent + text, out1, out2);
                }
                break;
            default:
                break;
        }
    }

    /** Igaz, ha az elemnek nincs elem- vagy megjegyzés-gyereke (csak szöveget tartalmaz). */
    private static boolean isTextOnly(Element element) {
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            short t = children.item(i).getNodeType();
            if (t == Node.ELEMENT_NODE || t == Node.COMMENT_NODE) {
                return false;
            }
        }
        return true;
    }

    /** Ugyanazt a sort a konzolra és a fájlba is kiírja. */
    private static void println(String line, PrintWriter out1, PrintWriter out2) {
        out1.println(line);
        out2.println(line);
    }
}
