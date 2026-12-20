package io.github.digitalsmile.tavern.net.transport;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

/// The TLS contexts of [Transport#tls]: a host's from its key store, a client's from a trust store
/// holding the host's certificate. A self-signed certificate made with `keytool` is enough: the
/// client trusts exactly the certificates it was given, not a public authority.
public final class TlsContexts {

    private TlsContexts() {
    }

    /// The host's context: its key and certificate from the PKCS#12 store `keys`.
    public static SSLContext server(Path keys, char[] password) throws IOException, GeneralSecurityException {
        var store = load(keys, password);
        var managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        managers.init(store, password);
        var context = SSLContext.getInstance("TLSv1.3");
        context.init(managers.getKeyManagers(), null, null);
        return context;
    }

    /// A client's context: trusts the certificates in the PKCS#12 store `trusted`.
    public static SSLContext client(Path trusted, char[] password) throws IOException, GeneralSecurityException {
        var managers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        managers.init(load(trusted, password));
        var context = SSLContext.getInstance("TLSv1.3");
        context.init(null, managers.getTrustManagers(), null);
        return context;
    }

    private static KeyStore load(Path file, char[] password) throws IOException, GeneralSecurityException {
        var store = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(file)) {
            store.load(in, password);
        }
        return store;
    }
}
