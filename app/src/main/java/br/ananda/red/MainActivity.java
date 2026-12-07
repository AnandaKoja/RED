package br.ananda.red;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.GregorianCalendar;

/**
 * RED: calendário de 2027. Cada toque num dia muda a marcação:
 * nada → rosa claro → rosa forte → vermelho → nada.
 * As marcações ficam salvas no celular e o app abre sempre no mês vigente.
 */
public class MainActivity extends Activity {
    static final int ANO = 2027;
    static final int TINTA = 0xFF1A1416, CINZA = 0xFF6B5E63, VERMELHO = 0xFFB3001B, LINHA = 0xFFF1E6E9;
    static final int[] FUNDOS = {Color.TRANSPARENT, 0xFFFAD1DC, 0xFFE8458B, 0xFFB3001B};
    static final int[] TEXTOS = {TINTA, TINTA, TINTA, Color.WHITE};
    static final String[] NOMES = {"Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho",
            "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"};
    static final String[] CORES = {"", ", rosa claro", ", rosa forte", ", vermelho"};

    SharedPreferences sp;
    ScrollView rolagem;
    final View[] blocos = new View[12];

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("red", MODE_PRIVATE);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout root = vbox();
        root.setBackgroundColor(Color.WHITE);

        // cabeçalho fixo
        LinearLayout cab = hbox();
        cab.setGravity(Gravity.BOTTOM);
        cab.setPadding(dp(18), dp(18), dp(18), dp(12));
        TextView titulo = tv(36, VERMELHO);
        titulo.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        titulo.setText("RED");
        TextView ano = tv(22, TINTA);
        ano.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        ano.setText(String.valueOf(ANO));
        ano.setGravity(Gravity.END);
        cab.addView(titulo, new LinearLayout.LayoutParams(0, -2, 1));
        cab.addView(ano, new LinearLayout.LayoutParams(-2, -2));
        root.addView(cab);
        View linha = new View(this);
        linha.setBackgroundColor(LINHA);
        root.addView(linha, new LinearLayout.LayoutParams(-1, dp(1)));

        // meses, um embaixo do outro
        rolagem = new ScrollView(this);
        LinearLayout lista = vbox();
        lista.setPadding(dp(14), 0, dp(14), dp(40));
        rolagem.addView(lista);
        root.addView(rolagem, new LinearLayout.LayoutParams(-1, 0, 1));

        Calendar hoje = Calendar.getInstance();
        for (int m = 0; m < 12; m++) {
            View bloco = mes(m, hoje);
            blocos[m] = bloco;
            lista.addView(bloco);
        }
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Abre sempre no mês vigente (antes de 2027: janeiro; depois: dezembro)
        Calendar hoje = Calendar.getInstance();
        int y = hoje.get(Calendar.YEAR);
        final int alvo = y < ANO ? 0 : y > ANO ? 11 : hoje.get(Calendar.MONTH);
        rolagem.post(() -> rolagem.scrollTo(0, blocos[alvo].getTop()));
    }

    View mes(int m, Calendar hoje) {
        LinearLayout bloco = vbox();
        bloco.setPadding(0, dp(18), 0, 0);

        TextView nome = tv(24, TINTA);
        nome.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        nome.setText(NOMES[m]);
        nome.setPadding(dp(4), 0, 0, dp(8));
        bloco.addView(nome);

        LinearLayout sem = hbox();
        for (String d : new String[]{"D", "S", "T", "Q", "Q", "S", "S"}) {
            TextView t = tv(12, CINZA);
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            t.setText(d);
            t.setGravity(Gravity.CENTER);
            sem.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        sem.setPadding(0, 0, 0, dp(6));
        bloco.addView(sem);

        Calendar c = new GregorianCalendar(ANO, m, 1);
        int inicio = c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        int total = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        int celulas = ((inicio + total + 6) / 7) * 7;
        boolean anoAtual = hoje.get(Calendar.YEAR) == ANO && hoje.get(Calendar.MONTH) == m;
        int diaHoje = hoje.get(Calendar.DAY_OF_MONTH);

        LinearLayout semana = null;
        for (int i = 0; i < celulas; i++) {
            if (i % 7 == 0) {
                semana = hbox();
                bloco.addView(semana, new LinearLayout.LayoutParams(-1, dp(48)));
            }
            FrameLayout cel = new FrameLayout(this);
            semana.addView(cel, new LinearLayout.LayoutParams(0, -1, 1));
            int dia = i - inicio + 1;
            if (dia < 1 || dia > total) continue;
            final boolean ehHoje = anoAtual && dia == diaHoje;
            final String chave = m + "-" + dia;
            final String rotulo = dia + " de " + NOMES[m] + (ehHoje ? ", hoje" : "");
            final TextView t = tv(16, TINTA);
            t.setText(String.valueOf(dia));
            t.setGravity(Gravity.CENTER);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(44), dp(44));
            lp.gravity = Gravity.CENTER;
            cel.addView(t, lp);
            estilo(t, sp.getInt(chave, 0), ehHoje, rotulo);
            t.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                int n = (sp.getInt(chave, 0) + 1) % 4;
                if (n == 0) sp.edit().remove(chave).apply();
                else sp.edit().putInt(chave, n).apply();
                estilo(t, n, ehHoje, rotulo);
            });
        }
        return bloco;
    }

    void estilo(TextView t, int nivel, boolean hoje, String rotulo) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(FUNDOS[nivel]);
        if (hoje) g.setStroke(dp(2), TINTA);
        t.setBackground(g);
        t.setTextColor(TEXTOS[nivel]);
        t.setTypeface(Typeface.create("sans-serif", (nivel > 0 || hoje) ? Typeface.BOLD : Typeface.NORMAL));
        t.setContentDescription(rotulo + CORES[nivel]);
    }

    // ---------- ajudantes ----------

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    LinearLayout vbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout hbox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    TextView tv(float sp, int cor) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(cor);
        return t;
    }
}
