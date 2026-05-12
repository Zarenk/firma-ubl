# Certificates (not tracked)

Place your signing material here. **These files are git-ignored on purpose — never commit them.**

| File | Description |
|------|-------------|
| `certificate.crt` | X.509 public certificate (PEM, `-----BEGIN CERTIFICATE-----`). In Peru, the digital certificate issued by an accredited CA, or the SUNAT test certificate (SOL credentials) for the *beta* environment. |
| `private_key_pkcs8.pem` | RSA private key in **PKCS#8** PEM format (`-----BEGIN PRIVATE KEY-----`). |

### Converting a `.pfx` / `.p12` to the files above

```bash
# Extract the certificate
openssl pkcs12 -in cert.pfx -clcerts -nokeys -out certificate.crt

# Extract the private key and convert it to PKCS#8 (unencrypted)
openssl pkcs12 -in cert.pfx -nocerts -nodes -out key.pem
openssl pkcs8 -topk8 -nocrypt -in key.pem -out private_key_pkcs8.pem
rm key.pem
```

For the SUNAT *beta* environment you can generate a self-signed certificate; for *production* you must use a certificate issued by an [accredited CA](https://www.indecopi.gob.pe/) (e.g. Camerfirma, Llama.pe, etc.).