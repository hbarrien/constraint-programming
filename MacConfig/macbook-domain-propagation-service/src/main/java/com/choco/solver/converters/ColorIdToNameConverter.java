package com.choco.solver.converters;

import com.choco.solver.interfaces.IdToNameConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class ColorIdToNameConverter implements IdToNameConverter {

    HashMap<Integer, String> map;

    public ColorIdToNameConverter() {

        map = new HashMap<Integer, String>();

        map.put(1, "silber");
        map.put(2, "grau");
        map.put(3, "schwarz");
    }

    public String getName(Integer id) {
        return map.get(id);
    }

}  // END ColorIdToNameConverter
