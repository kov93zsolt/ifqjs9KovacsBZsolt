package hu.domparse.ifqjs9;

import java.io.File;
import java.io.PrintWriter;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

public class DOMReadIFQJS9 {

    public static void main(String[] args) {
        try {
            // 1. Beolvasás
            File xmlFile = new File("XMLIFQJS9.xml");
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlFile);
            doc.getDocumentElement().normalize();

            // 2. Kimeneti fájl
            PrintWriter fajl = new PrintWriter("XMLIFQJS9_read.xml", "UTF-8");

            // 3. Gyökér kiírása, majd bejárás
            kiir(doc.getDocumentElement(), 0, fajl);

            fajl.close();
            System.out.println("Mentve: XMLIFQJS9_read.xml");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Egy elem kiírása
    static void kiir(Element elem, int melyseg, PrintWriter fajl) {
        String behuzas = "  ".repeat(melyseg);


        String sor = behuzas + "<" + elem.getNodeName();
        NamedNodeMap attr = elem.getAttributes();
        for (int i = 0; i < attr.getLength(); i++) {
            Node a = attr.item(i);
            sor += " " + a.getNodeName() + "=\"" + a.getNodeValue() + "\"";
        }
        sor += ">";


        NodeList gyerekek = elem.getChildNodes();
        boolean vanGyerekElem = false;
        for (int i = 0; i < gyerekek.getLength(); i++) {
            if (gyerekek.item(i).getNodeType() == Node.ELEMENT_NODE) {
                vanGyerekElem = true;
            }
        }

        if (!vanGyerekElem) {

            sor += elem.getTextContent().trim() + "</" + elem.getNodeName() + ">";
            System.out.println(sor);
            fajl.println(sor);
        } else {

            System.out.println(sor);
            fajl.println(sor);
            for (int i = 0; i < gyerekek.getLength(); i++) {
                if (gyerekek.item(i).getNodeType() == Node.ELEMENT_NODE) {
                    kiir((Element) gyerekek.item(i), melyseg + 1, fajl);
                }
            }
            String zaro = behuzas + "</" + elem.getNodeName() + ">";
            System.out.println(zaro);
            fajl.println(zaro);
        }
    }
}