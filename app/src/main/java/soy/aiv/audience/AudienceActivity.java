package soy.aiv.audience;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.net.URI;

/** Premier parcours local AU3. Les écrans définitifs relèvent de AU4. */
public final class AudienceActivity extends Activity {
    private SharedPreferences data;
    private LinearLayout form;
    private EditText company, product, thread, need, addition, body;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        data = getSharedPreferences("audience", MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int margin = Math.round(20 * getResources().getDisplayMetrics().density);
        form.setPadding(margin, margin, margin, margin);
        scroll.addView(form);
        setContentView(scroll);
        heading("Fiche entreprise");
        company = field("Entreprise", "company", false);
        product = field("Produit, public et problèmes que vous pouvez résoudre", "product", true);
        button("Enregistrer la fiche", () -> {
            profile();
            save();
            status.setText("Fiche enregistrée sur cet appareil.");
        });
        button("Transmettre la recherche à mon IA", this::discover);
        heading("Brouillon de travail");
        text("Recopiez le résultat de votre IA pour le relire sur cet appareil.");
        thread = field("Lien HTTPS du fil public", "thread", false);
        need = field("Besoin exprimé", "need", true);
        addition = field("Ce que le conseil ajoute au fil", "addition", true);
        body = field("Texte du conseil", "body", true);
        button("Relire le brouillon", this::review);
        status = text("");
        status.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    private AudienceDrafts.Company profile() {
        return new AudienceDrafts.Company(value(company), value(product));
    }

    private void discover() throws IOException {
        AudienceDrafts.Company p = profile();
        String prompt = AudienceDrafts.commonPrompt(
            "Étape de recherche : ouvre les règles publiques de la communauté et cite leur URL. "
            + "Si tu ne peux pas lire le fil, ses réponses et les règles, abstiens-toi.")
            + "\nFiche entreprise\n" + p.name + "\n" + p.product
            + "\nRetourne le lien HTTPS du fil, les règles consultées, le besoin, "
            + "ce que tu ajoutes et le corps du conseil. Si aucun fil ne convient, dis-le.";
        Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, prompt);
        new AlertDialog.Builder(this).setTitle("Transmettre à votre IA")
            .setMessage(prompt).setNegativeButton("Annuler", null)
            .setPositiveButton("Choisir l’application", (dialog, which) ->
                startActivity(Intent.createChooser(share, "Choisir votre IA"))).show();
    }

    private void review() {
        AudienceDrafts.Company p = profile();
        URI source = URI.create(value(thread));
        if (!"https".equalsIgnoreCase(source.getScheme()) || source.getHost() == null
                || source.getUserInfo() != null)
            throw new IllegalArgumentException("Entrez le lien HTTPS du fil public.");
        String counsel = value(body);
        String summary = source + "\n\nBesoin\n" + value(need) + "\n\nContribution\n"
            + value(addition) + "\n\n" + counsel + "\n\n"
            + AudienceDrafts.signatureFor(p)
            + "\n\nLe lien de signalement de la passerelle est requis avant publication.";
        save();
        new AlertDialog.Builder(this).setTitle("Aperçu du brouillon")
            .setMessage(summary).setPositiveButton("Revenir au brouillon", null).show();
    }

    private String value(EditText e) {
        String result = e.getText().toString().trim();
        if (result.isEmpty()) {
            e.requestFocus();
            throw new IllegalArgumentException("Champ requis : " + e.getHint());
        }
        return result;
    }

    private void save() {
        SharedPreferences.Editor edit = data.edit();
        for (EditText e : new EditText[]{company, product, thread, need, addition, body})
            edit.putString((String)e.getTag(), e.getText().toString());
        edit.apply();
    }

    @Override protected void onPause() { super.onPause(); save(); }

    private TextView text(String label) {
        TextView view = new TextView(this);
        view.setText(label);
        form.addView(view);
        return view;
    }

    private void heading(String label) { text(label).setTextSize(22); }

    private EditText field(String label, String key, boolean multiline) {
        TextView caption = text(label);
        EditText e = new EditText(this);
        e.setId(android.view.View.generateViewId());
        caption.setLabelFor(e.getId());
        e.setHint(label);
        e.setTag(key);
        e.setInputType(InputType.TYPE_CLASS_TEXT |
            (multiline ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        e.setText(data.getString(key, ""));
        form.addView(e);
        return e;
    }

    private interface Action { void run() throws IOException; }

    private void button(String label, Action action) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(view -> {
            try { action.run(); }
            catch (IOException | IllegalArgumentException ex) { status.setText(ex.getMessage()); }
        });
        form.addView(button);
    }
}
