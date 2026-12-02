package soy.aiv.audience;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;

/** Préparation locale. L'adaptateur MCP fournit les règles AU1, l'app fournit la fiche. */
public final class AudienceDrafts {
    private AudienceDrafts() {}

    public static String commonPrompt(String networkRules) throws IOException {
        InputStream input = AudienceDrafts.class.getResourceAsStream("/audience/charte.txt");
        if (input == null) throw new IOException("Charte absente du paquet");
        StringBuilder prompt = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) prompt.append(line).append('\n');
        }
        return prompt + "\nRègles applicables à ce fil\n" + required(networkRules);
    }

    public static final class Company {
        public final String name;
        public final String product;

        public Company(String name, String product) {
            this.name = required(name);
            if (this.name.matches("(?s).*\\p{Cntrl}.*"))
                throw new IllegalArgumentException("Nom sur une ligne requis");
            this.product = required(product);
        }
    }

    /** Champs de l'aperçu AU4. Les liens sont des données structurées pour le rendu natif. */
    public static final class Draft {
        public final URI thread;
        public final String need;
        public final String contribution;
        public final String body;
        public final String signature;
        public final URI signatureUrl = URI.create("https://aiv.soy/aiv-audience");
        public final String reportLabel = "Signaler comme spam";
        public final URI reportUrl;

        /** reportUrl provient de la passerelle pour cette intervention, jamais du modèle. */
        public Draft(Company company, URI thread, String need, String contribution,
                     String body, URI reportUrl) {
            this.thread = https(thread);
            this.need = required(need);
            this.contribution = required(contribution);
            this.body = required(body);
            this.signature = signatureFor(company);
            this.reportUrl = https(reportUrl);
        }
    }

    public static String signatureFor(Company company) {
        return "Conseil offert gratuitement par AIV Audience / " + company.name;
    }

    private static String required(String value) {
        if (value == null || value.trim().isEmpty())
            throw new IllegalArgumentException("Texte requis");
        return value.trim();
    }

    private static URI https(URI uri) {
        if (uri == null || !"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null || uri.getUserInfo() != null)
            throw new IllegalArgumentException("Lien HTTPS requis");
        return uri;
    }
}
