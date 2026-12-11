package hu.domparse.ifqjs9;

import java.io.File;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.*;

public class DOMModifyIFQJS9 {

    public static void main(String[] args) {
        try {
            File xmlFile = new File("XMLIFQJS9.xml");
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlFile);
            doc.getDocumentElement().normalize();

            // 1. módosítás: a k3 könyv kölcsönzésének határidejét meghosszabbítjuk

            NodeList kolcsonzesek = doc.getElementsByTagName("kolcsonzes");
            for (int i = 0; i < kolcsonzesek.getLength(); i++) {
                Element k = (Element) kolcsonzesek.item(i);
                if (k.getAttribute("k_o_k").equals("k3")) {
                    k.getElementsByTagName("hatarido").item(0).setTextContent("2024-01-15");
                    System.out.println("1. A k3 kölcsönzés új határideje: 2024-01-15");
                }
            }

            // 2. módosítás: ugyanez a kölcsönzés visszahozva -> igen

            for (int i = 0; i < kolcsonzesek.getLength(); i++) {
                Element k = (Element) kolcsonzesek.item(i);
                if (k.getAttribute("k_o_k").equals("k3")) {
                    k.getElementsByTagName("visszahozva").item(0).setTextContent("igen");
                    System.out.println("2. A k3 kölcsönzés visszahozva: igen");
                }
            }

            // 3. módosítás: a kt3 könyvtáros új nyelvet tanult (új elem hozzáadása)

            NodeList konyvtarosok = doc.getElementsByTagName("konyvtaros");
            for (int i = 0; i < konyvtarosok.getLength(); i++) {
                Element kt = (Element) konyvtarosok.item(i);
                if (kt.getAttribute("ktkod").equals("kt3")) {
                    Element ujNyelv = doc.createElement("nyelvtudas");
                    ujNyelv.setTextContent("angol");
                    kt.appendChild(doc.createTextNode("    "));
                    kt.appendChild(ujNyelv);
                    kt.appendChild(doc.createTextNode("\n    "));
                    System.out.println("3. A kt3 könyvtároshoz új nyelv került: angol");
                }
            }

            // 4. módosítás: az oj1 olvasójegyet egy másik könyvtáros (kt2) állította ki

            NodeList jegyek = doc.getElementsByTagName("olvasojegy");
            for (int i = 0; i < jegyek.getLength(); i++) {
                Element j = (Element) jegyek.item(i);
                if (j.getAttribute("ojkod").equals("oj1")) {
                    j.setAttribute("kt_oj", "kt2");
                    System.out.println("4. Az oj1 olvasójegy kiállítója: kt2");
                }
            }

            // A módosított dokumentum kiírása konzolra és fájlba

            Transformer t = TransformerFactory.newInstance().newTransformer();
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            t.transform(new DOMSource(doc), new StreamResult(System.out));
            t.transform(new DOMSource(doc), new StreamResult(new File("XMLIFQJS9_modified.xml")));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}