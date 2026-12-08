package pt.ubi.pdm.lembrete.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import pt.ubi.pdm.lembrete.data.Medicamento;

/** Textos da dose e do nome que aparecem nos cartões, nas notificações e no SMS. */
public class TextoTest {

    private static Medicamento med(String nome, String dosagem, String formato, double qtd, String instrucao) {
        Medicamento m = new Medicamento();
        m.nome = nome;
        m.dosagem = dosagem;
        m.formato = formato;
        m.quantidadePorToma = qtd;
        m.instrucao = instrucao;
        return m;
    }

    @Test
    public void umComprimidoFicaNoSingular() {
        assertEquals("1 comprimido, depois de comer",
                Texto.dose(med("Benuron", "400 mg", "comprimido", 1, "depois de comer")));
    }

    @Test
    public void maisDeUmFicaNoPlural() {
        assertEquals("2 cápsulas", Texto.dose(med("Omeprazol", "20 mg", "cápsula", 2, "")));
        assertEquals("4 gotas", Texto.dose(med("Vitamina D", "", "gota", 4, null)));
    }

    @Test
    public void mlNaoLevaS() {
        assertEquals("ml", Texto.unidade("ml", 5));
    }

    @Test
    public void semFormatoUsaUnidade() {
        assertEquals("unidades", Texto.unidade(null, 3));
        assertEquals("unidade", Texto.unidade("", 1));
    }

    @Test
    public void nomeSemDosagemNaoMostraNull() {
        assertEquals("Vitamina D", Texto.nome(med("Vitamina D", null, "gota", 1, "")));
        assertEquals("Benuron 400 mg", Texto.nome(med("Benuron", "400 mg", "comprimido", 1, "")));
    }
}
