package com.sunat.firma;

import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.w3c.dom.*;

import javax.xml.crypto.dsig.*;
import javax.xml.crypto.dsig.dom.DOMSignContext;
import javax.xml.crypto.dsig.keyinfo.KeyInfo;
import javax.xml.crypto.dsig.keyinfo.KeyInfoFactory;
import javax.xml.crypto.dsig.keyinfo.X509Data;
import javax.xml.crypto.dsig.spec.C14NMethodParameterSpec;
import javax.xml.crypto.dsig.spec.TransformParameterSpec;

import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import java.io.*;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Collections;

public class App {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Uso: java -jar firma-ubl.jar input.xml output.xml");
            return;
        }

        String inputPath = args[0];
        String outputPath = args[1];

        // 1. Leer certificado X.509
        InputStream certInput = App.class.getClassLoader().getResourceAsStream("certificates/certificate.crt");
        X509Certificate cert = (X509Certificate) CertificateFactory.getInstance("X.509")
                .generateCertificate(certInput);

        // 2. Leer clave privada en formato PKCS8
        InputStream keyInput = App.class.getClassLoader().getResourceAsStream("certificates/private_key_pkcs8.pem");
        PEMParser pemParser = new PEMParser(new InputStreamReader(keyInput));
        Object object = pemParser.readObject();
        JcaPEMKeyConverter converter = new JcaPEMKeyConverter();
        PrivateKey privateKey = converter.getPrivateKey((PrivateKeyInfo) object);
        pemParser.close();

        // 3. Cargar XML de entrada
        File inputFile = new File(inputPath);
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        Document doc = dbf.newDocumentBuilder().parse(inputFile);

        // Verificar que el nodo raiz tenga el atributo Id="DespatchAdvice"
        Element root = doc.getDocumentElement();
        System.out.println("Nodo raiz: " + root.getTagName());
        System.out.println("Atributo Id: " + root.getAttribute("Id"));

        // 5. Insertar la firma dentro del nodo <ext:ExtensionContent>
        String EXT_NS = "urn:oasis:names:specification:ubl:schema:xsd:CommonExtensionComponents-2";
        NodeList extensionContents = doc.getElementsByTagNameNS(EXT_NS, "ExtensionContent");
        if (extensionContents.getLength() == 0) {
            throw new Exception("No se encontro el nodo <ext:ExtensionContent>");
        }
        // Firma en la última ExtensionContent (para dejar la primera como vacía si existe)
        Node extensionContent = extensionContents.item(extensionContents.getLength() - 1);

        // Limpia todo el contenido previo (placeholder, comentarios, textos, etc.)
        while (extensionContent.hasChildNodes()) {
            extensionContent.removeChild(extensionContent.getFirstChild());
        }

        // No envolver en UBLDocumentSignatures: firmar directo dentro de ExtensionContent

        // 6. Firmar con XMLDSIG (RSA-SHA1) para compatibilidad SUNAT GRE
        XMLSignatureFactory fac = XMLSignatureFactory.getInstance("DOM");
        Reference ref = fac.newReference(
                "",
                fac.newDigestMethod(DigestMethod.SHA1, null),
                Collections.singletonList(fac.newTransform(Transform.ENVELOPED, (TransformParameterSpec) null)),
                null,
                null
        );

        SignedInfo si = fac.newSignedInfo(
                fac.newCanonicalizationMethod(CanonicalizationMethod.INCLUSIVE, (C14NMethodParameterSpec) null),
                fac.newSignatureMethod(SignatureMethod.RSA_SHA1, null),
                Collections.singletonList(ref)
        );

        KeyInfoFactory kif = fac.getKeyInfoFactory();
        X509Data x509Data = kif.newX509Data(Arrays.asList(
                cert.getSubjectX500Principal().getName(),
                cert
        ));
        KeyInfo ki = kif.newKeyInfo(Collections.singletonList(x509Data));

        XMLSignature signature = fac.newXMLSignature(si, ki, null, "SignatureSP", null);
        DOMSignContext signContext = new DOMSignContext(privateKey, extensionContent);
        // Firma sin prefijo para quedar como <Signature xmlns="http://www.w3.org/2000/09/xmldsig#">
        signContext.setDefaultNamespacePrefix("");
        signature.sign(signContext);

        // 7. Guardar el XML firmado
        File outputFile = new File(outputPath);
        Transformer transformer = TransformerFactory.newInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.ENCODING, "ISO-8859-1");
        transformer.transform(new DOMSource(doc), new StreamResult(outputFile));

        System.out.println("Documento firmado generado: " + outputFile.getAbsolutePath());
    }
}
