package com.choco.solver.converters;

import com.choco.solver.interfaces.NameToIdConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class ModelNameToIdConverter implements NameToIdConverter {

    HashMap<String, Integer> map;

    public ModelNameToIdConverter() {

        map = new HashMap<String, Integer>();

        map.put("Air", 1);
        map.put("Book", 2);
        map.put("Pro", 3);

        map.put("air", 1);
        map.put("book", 2);
        map.put("pro", 3);
    }

    public int getId(String name) {
        return map.get(name);
    }

}  // END ModelNameToIdConverter
