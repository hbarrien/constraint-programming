package com.choco.solver.converters;

import com.choco.solver.interfaces.IdToNameConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class AddonIdToNameConverter implements IdToNameConverter {

    HashMap<Integer, String> map;

    public AddonIdToNameConverter() {

        map = new HashMap<Integer, String>();

        map.put(1, "mouse");
        map.put(2, "sleeve");
        map.put(3, "giga");
        map.put(4, "vga");
        map.put(5, "dvi");
        map.put(6, "ear");
    }

    public String getName(Integer id) {
        return map.get(id);
    }

}  // END AddonIdToNameConverter
