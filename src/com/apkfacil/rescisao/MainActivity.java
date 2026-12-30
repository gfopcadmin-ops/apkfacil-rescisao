package com.apkfacil.rescisao;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.apkfacil.uikit.Ui;

import java.util.Calendar;

/**
 * Rescisão CLT — calculadora de rescisão trabalhista (APK Fácil, com.apkfacil.rescisao).
 * Estima saldo de salário, 13º proporcional, férias + 1/3, aviso prévio e multa do FGTS
 * conforme o motivo do desligamento. Offline, sem anúncios e sem permissões.
 */
public class MainActivity extends Activity {

    private static final int C1 = 0xFF4338CA, C2 = 0xFF7C3AED;
    private static final int DARK = 0xFF221A3A, AMBER = 0xFFFBBF24;

    private Ui ui;
    private EditText sal, adm, dem, fgts, dias;
    private TextView[] motivoChips = new TextView[4];
    private TextView[] vencChips = new TextView[2];
    private int motivo = 0; // 0 sem justa causa, 1 pedido, 2 acordo, 3 justa causa
    private int vencidas = 0; // 0 nao, 1 sim
    private LinearLayout resultBox;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ui = new Ui(this);
        ui.statusBar(C1);

        LinearLayout root = ui.col();
        root.addView(ui.hero("APK Fácil · Trabalhador CLT", "Rescisão CLT",
                "Calculadora de rescisão trabalhista: veja quanto você tem a receber.", C1, C2));

        LinearLayout body = ui.body();
        root.addView(body);

        // ---------- form ----------
        LinearLayout form = ui.card();
        form.addView(ui.tv("Seus dados", 16, ui.ink, true));

        form.addView(ui.tv("Salário bruto mensal", 13, ui.muted, false), ui.match(12));
        sal = (EditText) ui.input("Ex.: 2.500,00", false);
        form.addView(sal, ui.match(6));

        form.addView(ui.tv("Data de admissão", 13, ui.muted, false), ui.match(12));
        adm = (EditText) ui.input("dd/mm/aaaa", false);
        form.addView(adm, ui.match(6));

        form.addView(ui.tv("Data de demissão", 13, ui.muted, false), ui.match(12));
        dem = (EditText) ui.input("dd/mm/aaaa", false);
        form.addView(dem, ui.match(6));

        form.addView(ui.tv("Dias trabalhados no mês da saída", 13, ui.muted, false), ui.match(12));
        dias = (EditText) ui.input("30", true);
        dias.setText("30");
        form.addView(dias, ui.match(6));

        form.addView(ui.tv("Motivo do desligamento", 13, ui.muted, false), ui.match(14));
        String[] motivos = {"Sem justa causa", "Pedido de demissão", "Acordo (art. 484-A)", "Justa causa"};
        LinearLayout mrow = ui.col();
        LinearLayout r1 = ui.row();
        LinearLayout r2 = ui.row();
        r1.setPadding(0, ui.dp(8), 0, 0);
        r2.setPadding(0, ui.dp(8), 0, 0);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView c = ui.chip(motivos[i], i == 0, C1);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { motivo = idx; paintMotivo(); }
            });
            motivoChips[i] = c;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = ui.dp(8); lp.topMargin = ui.dp(8);
            if (i < 2) r1.addView(c, lp); else r2.addView(c, lp);
        }
        mrow.addView(r1); mrow.addView(r2);
        form.addView(mrow);

        form.addView(ui.tv("Você tem férias vencidas (período completo não tirado)?", 13, ui.muted, false), ui.match(14));
        LinearLayout vrow = ui.row();
        String[] vopts = {"Não", "Sim, 1 período"};
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            TextView c = ui.chip(vopts[i], i == 0, C2);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { vencidas = idx; paintMotivo(); }
            });
            vencChips[i] = c;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = ui.dp(8); lp.topMargin = ui.dp(8);
            vrow.addView(c, lp);
        }
        form.addView(vrow);

        form.addView(ui.tv("Saldo do FGTS (opcional — deixe vazio para estimar)", 13, ui.muted, false), ui.match(14));
        fgts = (EditText) ui.input("Ex.: 4.800,00", false);
        form.addView(fgts, ui.match(6));
        body.addView(form);

        TextView calc = ui.button("Calcular rescisão", C1, C2);
        calc.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { calcular(); }
        });
        body.addView(calc);

        // ---------- result ----------
        resultBox = ui.col();
        body.addView(resultBox);

        // ---------- rules ----------
        LinearLayout rules = ui.card();
        rules.addView(ui.tv("O que cada verba significa", 16, ui.ink, true));
        rules.addView(rule("Saldo de salário", "Dias trabalhados no mês da saída, divididos por 30 e multiplicados pelo salário."));
        rules.addView(rule("13º proporcional", "1/12 do salário por mês trabalhado (ou fração de 15 dias ou mais) no ano."));
        rules.addView(rule("Férias + 1/3", "1/12 por mês do período aquisitivo em aberto, mais o terço constitucional. Férias vencidas são pagas por inteiro."));
        rules.addView(rule("Aviso prévio", "Sem justa causa: 30 dias + 3 dias por ano trabalhado (máximo 90). No acordo, paga-se a metade."));
        rules.addView(rule("Multa do FGTS", "40% sobre o saldo do FGTS na dispensa sem justa causa; 20% no acordo; 0% no pedido de demissão e na justa causa."));
        rules.addView(rule("Descontos", "O app estima os valores brutos. INSS, IRRF e eventuais descontos (vale-transporte, adiantamentos) não são abatidos."));
        body.addView(rules);

        TextView foot = ui.tv("Feito pela APK Fácil · usa regras da CLT e é uma estimativa: não substitui o TRCT, contador ou sindicato. Confira o documento oficial da empresa.", 12, ui.muted, false);
        foot.setPadding(0, ui.dp(14), 0, 0);
        body.addView(foot);

        setContentView(ui.scroll(root));

        // default dates
        Calendar now = Calendar.getInstance();
        dem.setText(String.format("%02d/%02d/%04d", now.get(Calendar.DAY_OF_MONTH), now.get(Calendar.MONTH) + 1, now.get(Calendar.YEAR)));
        paintMotivo();
    }

    private LinearLayout rule(String t, String d) {
        LinearLayout c = ui.col();
        c.setPadding(0, ui.dp(8), 0, 0);
        c.addView(ui.tv(t, 14.5f, ui.ink, true));
        c.addView(ui.tv(d, 13, ui.muted, false));
        return c;
    }

    private void paintMotivo() {
        for (int i = 0; i < 4; i++) {
            motivoChips[i].setBackground(motivoChips[i].getBackground() == null ? null : null);
            boolean on = i == motivo;
            motivoChips[i].setTextColor(on ? 0xFFFFFFFF : ui.ink);
            motivoChips[i].setBackground(on ? ui.rd(C1, 20) : ui.rdStroke(ui.card, 20, ui.line, 1.2f));
            motivoChips[i].setTypeface(on ? Ui.heavy() : android.graphics.Typeface.DEFAULT);
        }
        for (int i = 0; i < 2; i++) {
            boolean on = i == vencidas;
            vencChips[i].setTextColor(on ? 0xFFFFFFFF : ui.ink);
            vencChips[i].setBackground(on ? ui.rd(C2, 20) : ui.rdStroke(ui.card, 20, ui.line, 1.2f));
            vencChips[i].setTypeface(on ? Ui.heavy() : android.graphics.Typeface.DEFAULT);
        }
    }

    // ---------- date helpers ----------

    private static int[] parseDate(String s) {
        if (s == null) return null;
        String[] p = s.trim().split("/");
        if (p.length != 3) return null;
        try {
            int d = Integer.parseInt(p[0].trim()), m = Integer.parseInt(p[1].trim()), y = Integer.parseInt(p[2].trim());
            if (y < 1950 || y > 2100 || m < 1 || m > 12 || d < 1 || d > 31) return null;
            Calendar c = Calendar.getInstance();
            c.setLenient(false);
            c.set(y, m - 1, d, 0, 0, 0);
            c.getTime();
            return new int[]{y, m, d};
        } catch (Exception e) { return null; }
    }

    private static long millis(int[] dt) {
        Calendar c = Calendar.getInstance();
        c.set(dt[0], dt[1] - 1, dt[2], 12, 0, 0);
        return c.getTimeInMillis();
    }

    private static int daysInMonth(int y, int m) {
        Calendar c = Calendar.getInstance();
        c.set(y, m - 1, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    /** Months between start and end where the overlap has 15+ days. */
    private static int qualifyingMonths(int[] s, int[] e) {
        int count = 0;
        int y = s[0], m = s[1];
        while (y < e[0] || (y == e[0] && m <= e[1])) {
            int first = (y == s[0] && m == s[1]) ? s[2] : 1;
            int last = (y == e[0] && m == e[1]) ? e[2] : daysInMonth(y, m);
            if (last >= first && (last - first + 1) >= 15) count++;
            m++;
            if (m > 12) { m = 1; y++; }
        }
        return count;
    }

    private static int[] addYears(int[] d, int n) {
        int y = d[0] + n, m = d[1], day = Math.min(d[2], daysInMonth(y, m));
        return new int[]{y, m, day};
    }

    // ---------- calculation ----------

    private void addKV(LinearLayout box, String k, String v, int color, boolean bold) {
        LinearLayout r = ui.row();
        r.setPadding(0, ui.dp(6), 0, ui.dp(6));
        TextView a = ui.tv(k, 13.5f, 0xFFB9B0D6, false);
        r.addView(a, ui.weight(1f));
        TextView b = ui.tv(v, 14.5f, color, bold);
        b.setGravity(Gravity.END);
        r.addView(b);
        box.addView(r);
    }

    private void calcular() {
        resultBox.removeAllViews();
        double salario = Ui.parse(sal.getText().toString());
        int[] a = parseDate(adm.getText().toString());
        int[] d = parseDate(dem.getText().toString());
        int diasTrab = (int) Ui.parse(dias.getText().toString());
        if (diasTrab < 1 || diasTrab > 31) diasTrab = 30;

        if (salario != Double.NaN && salario > 0 && a == null) {
            ui.toast("Informe a data de admissão no formato dd/mm/aaaa");
            return;
        }
        if (d == null || a == null || !(salario > 0)) {
            if (a == null || d == null) ui.toast("Confira as datas (dd/mm/aaaa)");
            if (d != null && a != null && millis(d) < millis(a)) { ui.toast("A demissão não pode ser antes da admissão"); return; }
            if (!(salario > 0)) ui.toast("Informe o salário bruto");
            return;
        }
        if (millis(d) < millis(a)) { ui.toast("A demissão não pode ser antes da admissão"); return; }

        // tempo de empresa
        int anos = d[0] - a[0];
        int meses = d[1] - a[1];
        int diasRest = d[2] - a[2];
        if (diasRest < 0) meses--;
        if (meses < 0) { anos--; meses += 12; }
        if (anos < 0) { anos = 0; meses = 0; }
        int totalMeses = anos * 12 + meses;

        double saldoSalario = salario / 30.0 * diasTrab;

        // 13º: meses do ano da demissão
        int[] jan = new int[]{d[0], 1, 1};
        int[] start13 = millis(a) > millis(jan) ? a : jan;
        int meses13 = qualifyingMonths(start13, d);
        double decimo = salario * Math.min(12, meses13) / 12.0;

        // férias: periodo aquisitivo corrente (após o último aniversário de admissão)
        int[] aq = addYears(a, anos);
        // se aniversario ainda nao chegou no ano da demissao, o ultimo aniversario foi no ano anterior
        if (millis(aq) > millis(d)) aq = addYears(a, Math.max(0, anos - 1));
        int mesesFerias = qualifyingMonths(aq, d);
        double feriasProp = salario * Math.min(12, mesesFerias) / 12.0;
        boolean temVencida = vencidas == 1 && anos >= 1;
        double feriasVenc = temVencida ? salario : 0;

        // aviso prévio
        double aviso = 0;
        int diasAviso = 0;
        if (motivo == 0) {
            diasAviso = Math.min(90, 30 + 3 * anos);
            aviso = salario / 30.0 * diasAviso;
        } else if (motivo == 2) {
            diasAviso = 30;
            aviso = salario / 30.0 * 15;
        }

        double feriasBase = feriasProp + feriasVenc;
        double terco = feriasBase / 3.0;
        double verbas = saldoSalario + decimo + feriasBase + terco + aviso;

        // FGTS
        double fgtsInformado = Ui.parse(fgts.getText().toString());
        double fgtsEstimado = (fgtsInformado == fgtsInformado && fgtsInformado > 0) ? fgtsInformado : salario * 0.08 * totalMeses;
        double pctMulta = motivo == 0 ? 0.40 : (motivo == 2 ? 0.20 : 0.0);
        double multa = fgtsEstimado * pctMulta;
        boolean saca = motivo == 0 || motivo == 2;
        double saquePct = motivo == 2 ? 0.80 : 1.0;

        // ---------- render ----------
        LinearLayout panel = ui.panel(DARK, 26, 18);
        panel.setLayoutParams(ui.match(16));
        panel.addView(ui.tv("TOTAL A RECEBER (BRUTO)", 11.5f, 0xFFB9B0D6, true));
        TextView big = ui.tv(Ui.brl(verbas + multa), 32, AMBER, true);
        big.setPadding(0, ui.dp(4), 0, ui.dp(2));
        panel.addView(big);
        panel.addView(ui.tv("Tempo de empresa: " + anos + " ano(s) e " + meses + " mês(es) · " + totalMeses + " meses", 12.5f, 0xFFB9B0D6, false));
        View div = new View(this);
        div.setBackgroundColor(0x33FFFFFF);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(1));
        dlp.topMargin = ui.dp(12); dlp.bottomMargin = ui.dp(6);
        div.setLayoutParams(dlp);
        panel.addView(div);

        addKV(panel, "Saldo de salário (" + diasTrab + " dias)", Ui.brl(saldoSalario), 0xFFFFFFFF, false);
        addKV(panel, "13º proporcional (" + meses13 + "/12)", Ui.brl(decimo), 0xFFFFFFFF, false);
        addKV(panel, "Férias proporcionais (" + mesesFerias + "/12)", Ui.brl(feriasProp), 0xFFFFFFFF, false);
        if (temVencida) addKV(panel, "Férias vencidas (1 período)", Ui.brl(feriasVenc), 0xFFFFFFFF, false);
        addKV(panel, "1/3 constitucional sobre férias", Ui.brl(terco), 0xFFFFFFFF, false);
        if (aviso > 0) addKV(panel, "Aviso prévio indenizado (" + diasAviso + " dias)", Ui.brl(aviso), 0xFFFFFFFF, false);
        if (multa > 0) addKV(panel, "Multa do FGTS (" + (int) Math.round(pctMulta * 100) + "%)", Ui.brl(multa), 0xFF86EFAC, true);

        // explanation for zeroed items
        String nota = "";
        if (motivo == 1) nota = "No pedido de demissão não há aviso indenizado nem multa do FGTS; o saldo do FGTS não é sacado.";
        else if (motivo == 2) nota = "No acordo (art. 484-A) a multa do FGTS é de 20% e o saque é de até 80% do saldo.";
        else if (motivo == 3) nota = "Na justa causa você recebe apenas saldo de salário e férias vencidas; não há multa do FGTS.";
        else nota = "Na dispensa sem justa causa há saque integral do FGTS e multa de 40%. O aviso prévio cresce 3 dias por ano trabalhado.";
        TextView nt = ui.tv(nota, 12.5f, 0xFFD9D2F0, false);
        nt.setPadding(0, ui.dp(10), 0, 0);
        panel.addView(nt);
        resultBox.addView(panel);

        // FGTS card
        LinearLayout fc = ui.card();
        fc.addView(ui.tv("FGTS estimado", 15.5f, ui.ink, true));
        fc.addView(ui.kv("Saldo estimado do FGTS", Ui.brl(fgtsEstimado), ui.ink, true));
        if (fgtsInformado != fgtsInformado || fgtsInformado <= 0)
            fc.addView(ui.tv("Estimado como 8% do salário × " + totalMeses + " meses, sem correção monetária. Informe o saldo real do app FGTS para maior precisão.", 12, ui.muted, false));
        fc.addView(ui.kv("Multa (" + (int) Math.round(pctMulta * 100) + "%)", Ui.brl(multa), multa > 0 ? ui.ok : ui.muted, true));
        fc.addView(ui.kv("Saque permitido", saca ? Ui.brl(fgtsEstimado * saquePct) : "Não", saca ? ui.ok : ui.muted, true));
        resultBox.addView(fc);

        TextView warn = ui.tv("Simulação aproximada. O valor oficial está no TRCT assinado pela empresa e homologado pelo sindicato (quando exigido).", 12, ui.muted, false);
        warn.setPadding(ui.dp(4), ui.dp(10), ui.dp(4), 0);
        resultBox.addView(warn);

        // scroll to result
        resultBox.requestFocus();
    }
}

