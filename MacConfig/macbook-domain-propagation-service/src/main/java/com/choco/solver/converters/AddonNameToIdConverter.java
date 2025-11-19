package com.choco.solver.converters;

import com.choco.solver.interfaces.NameToIdConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

// mouse=1, sleeve=2, giga=3, vga=4, dvi=5, ear=6
@Component
public class AddonNameToIdConverter implements NameToIdConverter {

    HashMap<String, Integer> map;

    public AddonNameToIdConverter() {

        map = new HashMap<String, Integer>();

        map.put("mouse", 1);
        map.put("sleeve", 2);
        map.put("case", 2);
        map.put("giga", 3);
        map.put("vga", 4);
        map.put("dvi", 5);
        map.put("ear", 6);
    }

    public int getId(String name) {
        return map.get(name);
    }

}  // END AddonNameToIdConverter
