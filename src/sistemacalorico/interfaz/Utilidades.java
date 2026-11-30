package sistemacalorico.interfaz;

import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

// metodos de ayuda que usan las ventanas
public class Utilidades {

    private Utilidades() {
    }

    // pasa el texto a numero aceptando coma o punto (8,5 o 8.5)
    public static double parsearDecimal(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new NumberFormatException("vacio");
        }
        return Double.parseDouble(texto.trim().replace(',', '.'));
    }

    // deja el spinner listo para elegir fechas con formato aaaa-mm-dd
    public static void configurarSpinnerFecha(JSpinner spinner, LocalDate valorInicial) {
        spinner.setModel(new SpinnerDateModel());
        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, "yyyy-MM-dd");
        editor.getFormat().setLenient(false); // asi no acepta fechas como el mes 13
        spinner.setEditor(editor);
        fijarFecha(spinner, valorInicial);
    }

    // lee la fecha del spinner, si lo escrito no es una fecha real lanza una excepcion
    public static LocalDate fechaDe(JSpinner spinner) {
        try {
            spinner.commitEdit();
        } catch (ParseException e) {
            throw new IllegalArgumentException("fecha invalida");
        }
        Date valor = (Date) spinner.getValue();
        return valor.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static void fijarFecha(JSpinner spinner, LocalDate fecha) {
        spinner.setValue(Date.from(fecha.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }
}
