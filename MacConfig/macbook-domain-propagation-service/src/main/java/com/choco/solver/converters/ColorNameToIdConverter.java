package com.choco.solver.converters;

import com.choco.solver.interfaces.NameToIdConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class ColorNameToIdConverter implements NameToIdConverter {

    HashMap<String, Integer> map;

    public ColorNameToIdConverter() {

        map = new HashMap<String, Integer>();

        map.put("silber", 1);
        map.put("grau", 2);
        map.put("schwarz", 3);

        map.put("silver", 1);
        map.put("grey", 2);
        map.put("black", 3);
    }

    public int getId(String name) {
        return map.get(name);
    }

}  // END ColorNameToIdConverter
