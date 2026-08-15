package it.bancasandbox.instantpayments.iso20022;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Parsing DOM dei messaggi ISO 20022, senza binding via XSD ufficiale (troppo pesante per
 * questo contesto) ma fedele ai nomi degli elementi reali dello schema. Il parser XML è
 * hardenizzato contro attacchi XXE: DTD disabilitate, nessuna risoluzione di entità esterne.
 */
final class Iso20022Xml {

    private Iso20022Xml() {
    }

    static Document parse(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new InputSource(new StringReader(xml)));
        } catch (ParserConfigurationException | IOException | org.xml.sax.SAXException e) {
            throw new Iso20022ParseException("XML ISO 20022 non valido", e);
        }
    }

    static Element requireChild(Element parent, String localName) {
        return child(parent, localName)
                .orElseThrow(() -> new Iso20022ParseException("Elemento obbligatorio mancante: " + localName));
    }

    static Optional<Element> child(Element parent, String localName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE && localName.equals(node.getLocalName())) {
                return Optional.of((Element) node);
            }
        }
        return Optional.empty();
    }

    static List<Element> children(Element parent, String localName) {
        List<Element> result = new ArrayList<>();
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE && localName.equals(node.getLocalName())) {
                result.add((Element) node);
            }
        }
        return result;
    }

    static String text(Element parent, String localName) {
        return requireChild(parent, localName).getTextContent().trim();
    }

    static Optional<String> optionalText(Element parent, String localName) {
        return child(parent, localName).map(e -> e.getTextContent().trim());
    }

    /** Naviga un percorso di elementi annidati, es. path("Dbtr","Nm"). */
    static Element path(Element root, String... localNames) {
        Element current = root;
        for (String name : localNames) {
            current = requireChild(current, name);
        }
        return current;
    }

    static Optional<Element> optionalPath(Element root, String... localNames) {
        Element current = root;
        for (String name : localNames) {
            Optional<Element> next = child(current, name);
            if (next.isEmpty()) {
                return Optional.empty();
            }
            current = next.get();
        }
        return Optional.of(current);
    }
}
