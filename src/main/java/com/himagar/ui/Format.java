package com.himagar.ui;

import com.himagar.i18n.Messages;
import com.himagar.model.PotatoLot;
import com.himagar.model.StoredCrop;

import java.util.Locale;

/** Turns numbers and crop names into text in the current language. */
final class Format {

    private Format() {
    }

    /** 1250.5 -> "1,250.50" */
    static String number(double value) {
        return String.format(Locale.US, "%,.2f", value);
    }

    /** "7,500.00 BDT" or "7,500.00 টাকা" */
    static String money(double value) {
        return Messages.get("money", number(value));
    }

    /** "1,250.00 kg" or "1,250.00 কেজি" */
    static String kg(double value) {
        return Messages.get("weight", number(value));
    }

    /** Crop name for the screen: potato is translated, a typed crop name is shown as typed. */
    static String crop(StoredCrop lot) {
        return crop(lot.cropLabel());
    }

    static String crop(String label) {
        return PotatoLot.LABEL.equals(label) ? Messages.get("crop.potato") : label;
    }
}
