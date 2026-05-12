# firma-ubl

Small, dependency-light **Java/Maven CLI** that applies an **enveloped XML digital signature** (XML-DSig) to **UBL 2.1** XML documents — the signing step required by Peru's tax authority (**SUNAT**) for electronic invoices, boletas, credit/debit notes and *guías de remisión* (despatch advices).

It takes an unsigned UBL XML, finds the `ext:ExtensionContent` placeholder mandated by the SUNAT spec, and inserts a `ds:Signature` element (RSA-SHA1, inclusive C14N, enveloped transform) carrying the signer's `X509Certificate`. The output is a byte-for-byte SUNAT-compatible document ready to be zipped and sent to the SOL web service.

> Built as a focused microservice/tool extracted from a larger e-invoicing system. Java was chosen for the maturity of its XML-DSig stack (`javax.xml.crypto`, Apache Santuario, BouncyCastle, XAdES4j).

---

## What it does

- Loads an **X.509 certificate** (`certificate.crt`, PEM) and an **RSA private key** in **PKCS#8** PEM format (`private_key_pkcs8.pem`).
- Parses the input UBL XML (namespace-aware) and locates the last `ext:ExtensionContent` node (`urn:oasis:names:specification:ubl:schema:xsd:CommonExtensionComponents-2`).
- Clears any placeholder content and writes a `<Signature xmlns="http://www.w3.org/2000/09/xmldsig#" Id="SignatureSP">` element:
  - `SignatureMethod` — `rsa-sha1`
  - `CanonicalizationMethod` — inclusive C14N
  - `Reference URI=""` with an **enveloped-signature** transform and `sha1` digest
  - `KeyInfo` → `X509Data` with the subject DN and the certificate
- Serializes the signed document with `ISO-8859-1` encoding (as expected by SUNAT).

## Tech stack

| | |
|---|---|
| Language | Java 11 |
| Build | Maven (`maven-assembly-plugin` → fat JAR) |
| Crypto / XML | `javax.xml.crypto.dsig` (JSR-105), Apache Santuario `xmlsec` 2.3, BouncyCastle `bcpkix-jdk15on` 1.70, XAdES4j 1.3.2, JAXB 2.3 |

## Build

```bash
mvn clean package
# produces: target/firma-ubl-1.0-SNAPSHOT-jar-with-dependencies.jar
```

## Usage

1. Drop your signing material into `src/main/resources/certificates/` — `certificate.crt` and `private_key_pkcs8.pem`. See [`certificates/README.md`](src/main/resources/certificates/README.md) for how to derive them from a `.pfx`/`.p12`. **These files are git-ignored; never commit them.**
2. Run:

```bash
java -jar target/firma-ubl-1.0-SNAPSHOT-jar-with-dependencies.jar  input-ubl.xml  signed-ubl.xml
```

The input XML must contain at least one `ext:UBLExtensions/ext:UBLExtension/ext:ExtensionContent` element (the standard SUNAT envelope). The signature is inserted into the **last** `ExtensionContent`, leaving an earlier empty one available if your template uses one.

## Project layout

```
firma-ubl/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/sunat/firma/App.java        # CLI entry point + signing logic
    │   └── resources/certificates/              # cert + key go here (git-ignored)
    └── test/java/com/sunat/firma/
```

## Notes & roadmap

- Current build signs with **RSA-SHA1** for maximum SUNAT compatibility (the SOL validator still expects SHA-1 on most document types). `XAdES4j` is already on the classpath to add a **XAdES-BES** signing profile when needed.
- Possible extensions: wrap as an HTTP microservice (Spring Boot / Javalin), read the key from a `.pfx` directly, support SHA-256, batch signing.

## License

MIT — see [`LICENSE`](LICENSE).