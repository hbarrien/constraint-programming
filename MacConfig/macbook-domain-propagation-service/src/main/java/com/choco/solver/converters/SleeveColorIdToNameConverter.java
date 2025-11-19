package com.choco.solver.converters;

import com.choco.solver.interfaces.IdToNameConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class SleeveColorIdToNameConverter implements IdToNameConverter {

    HashMap<Integer, String> map;

    public SleeveColorIdToNameConverter() {

        map = new HashMap<Integer, String>();

        map.put(0, "none");
        map.put(1, "weiss");
        map.put(2, "rot");
        map.put(3, "orange");
        map.put(4, "blau");
        map.put(5, "scwarz");
    }

    public String getName(Integer id) {
        return map.get(id);
    }

}  // END SleeveColorIdToNameConverter
