package hu.domparse.ifqjs9;

import java.io.File;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

public class DOMQueryIFQJS9 {

    public static void main(String[] args) {
        try {
            File xmlFile = new File("XMLIFQJS9.xml");
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(xmlFile);
            doc.getDocumentElement().normalize();

            // 1. lekérdezés: a még vissza nem hozott kölcsönzések
            System.out.println("1. Vissza nem hozott kölcsönzések:");
            NodeList kolcsonzesek = doc.getElementsByTagName("kolcsonzes");
            for (int i = 0; i < kolcsonzesek.getLength(); i++) {
                Element k = (Element) kolcsonzesek.item(i);
                String vissza = k.getElementsByTagName("visszahozva").item(0).getTextContent();
                if (vissza.equals("nem")) {
                    System.out.println("  könyv: " + k.getAttribute("k_o_k")
                            + ", olvasó: " + k.getAttribute("k_o_o")
                            + ", határidő: " + k.getElementsByTagName("hatarido").item(0).getTextContent());
                }
            }

            // 2. lekérdezés: az o1 olvasó telefonszámai
            System.out.println("2. Az o1 olvasó telefonszámai:");
            NodeList olvasok = doc.getElementsByTagName("olvaso");
            for (int i = 0; i < olvasok.getLength(); i++) {
                Element o = (Element) olvasok.item(i);
                if (o.getAttribute("okod").equals("o1")) {
                    NodeList telefonok = o.getElementsByTagName("telefonszam");
                    for (int j = 0; j < telefonok.getLength(); j++) {
                        System.out.println("  " + telefonok.item(j).getTextContent());
                    }
                }
            }

            // 3. lekérdezés: az sz1 szerző könyvei
            System.out.println("3. Az sz1 szerző könyvei:");
            NodeList konyvek = doc.getElementsByTagName("konyv");
            for (int i = 0; i < konyvek.getLength(); i++) {
                Element k = (Element) konyvek.item(i);
                if (k.getAttribute("sz_k").equals("sz1")) {
                    System.out.println("  " + k.getElementsByTagName("konyvcim").item(0).getTextContent());
                }
            }

            // 4. lekérdezés: a diák típusú olvasójegyek
            System.out.println("4. Diák típusú olvasójegyek:");
            NodeList jegyek = doc.getElementsByTagName("olvasojegy");
            for (int i = 0; i < jegyek.getLength(); i++) {
                Element j = (Element) jegyek.item(i);
                String tipus = j.getElementsByTagName("tipus").item(0).getTextContent();
                if (tipus.equals("diák")) {
                    System.out.println("  jegy: " + j.getAttribute("ojkod")
                            + ", díj: " + j.getElementsByTagName("dij").item(0).getTextContent());
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}