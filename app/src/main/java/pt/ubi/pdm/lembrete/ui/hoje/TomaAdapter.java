package pt.ubi.pdm.lembrete.ui.hoje;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import pt.ubi.pdm.lembrete.data.Medicamento;
import pt.ubi.pdm.lembrete.data.Toma;
import pt.ubi.pdm.lembrete.databinding.ItemTomaBinding;
import pt.ubi.pdm.lembrete.util.Texto;

/** As tomas que faltam hoje (ListView + ArrayAdapter, como no Lab 8). */
public class TomaAdapter extends ArrayAdapter<Toma> {

    private Map<String, Medicamento> medicamentos = new HashMap<>();

    public TomaAdapter(Context ctx) {
        super(ctx, 0);
    }

    public void definir(List<Toma> tomas, Map<String, Medicamento> medicamentos) {
        this.medicamentos = medicamentos;
        clear();
        addAll(tomas);
    }

    @Override
    public View getView(int posicao, View reaproveitada, ViewGroup pai) {
        ItemTomaBinding item = reaproveitada == null
                ? ItemTomaBinding.inflate(LayoutInflater.from(getContext()), pai, false)
                : ItemTomaBinding.bind(reaproveitada);
        Toma toma = getItem(posicao);
        Medicamento m = medicamentos.get(toma.medicamentoId);
        item.txtHora.setText(Texto.hora(getContext(), toma.horaPrevista));
        item.txtNome.setText(toma.nomeMedicamento);
        item.txtDose.setText(m == null ? "" : Texto.dose(m));
        return item.getRoot();
    }
}
