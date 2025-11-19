package com.choco.solver.converters;

import com.choco.solver.interfaces.IdToNameConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class ModelIdToNameConverter implements IdToNameConverter {

    HashMap<Integer, String> map;

    public ModelIdToNameConverter() {

        map = new HashMap<Integer, String>();

        map.put(1, "air");
        map.put(2, "book");
        map.put(3, "pro");
    }

    public String getName(Integer id) {
        return map.get(id);
    }

}  // END ModelIdToNameConverter
