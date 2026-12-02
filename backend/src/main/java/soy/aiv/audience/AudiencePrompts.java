package soy.aiv.audience;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Résultats MCP à sérialiser sous result par le transport de l'APK. */
public final class AudiencePrompts {
    public static final String NAME = "preparer_conseil";

    /** L'APK fournit la fiche active et les règles AU1 de la communauté sélectionnée. */
    public interface Context {
        AudienceDrafts.Company company() throws IOException;
        String communityRules(String community) throws IOException;
    }

    private final Context context;

    public AudiencePrompts(Context context) {
        this.context = context;
    }

    public Map<String, Object> list() {
        Map<String, Object> community = new LinkedHashMap<>();
        community.put("name", "communaute");
        community.put("description", "Identifiant de communauté reconnu par la passerelle");
        community.put("required", true);
        Map<String, Object> prompt = new LinkedHashMap<>();
        prompt.put("name", NAME);
        prompt.put("description", "Chercher une discussion publique pour la fiche active et préparer un conseil.");
        prompt.put("arguments", Collections.singletonList(community));
        return Collections.singletonMap("prompts", Collections.singletonList(prompt));
    }

    /** Le transport traduit une demande invalide en erreur JSON-RPC -32602. */
    public Map<String, Object> get(String name, Map<String, ?> arguments) throws IOException {
        if (!NAME.equals(name) || arguments == null || arguments.size() != 1
                || !(arguments.get("communaute") instanceof String)) {
            throw new IllegalArgumentException("Prompt ou arguments inconnus");
        }
        String community = ((String) arguments.get("communaute")).trim();
        if (community.isEmpty()) throw new IllegalArgumentException("Communauté requise");
        String prompt = AudienceDrafts.commonPrompt(context.communityRules(community));
        AudienceDrafts.Company company = context.company();
        if (company == null) throw new IOException("Fiche entreprise absente");
        String profile = "Données de la fiche entreprise\nNom : " + company.name
                + "\nProduit : " + company.product;
        return Collections.singletonMap("messages", Arrays.asList(message(prompt), message(profile)));
    }

    private static Map<String, Object> message(String value) {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("type", "text");
        content.put("text", value);
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "user");
        message.put("content", content);
        return message;
    }
}
