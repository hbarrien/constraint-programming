package com.choco.solver.converters;

import com.choco.solver.interfaces.NameToIdConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

// SleeveColor: [none=0, white=1, red=2, orange=3, blue=4, black=5]
@Component
public class SleeveColorNameToIdConverter implements NameToIdConverter {

    HashMap<String, Integer> map;

    public SleeveColorNameToIdConverter()  {

        map = new HashMap<String, Integer>();

        map.put("none", 0);
        map.put("white", 1);
        map.put("red", 2);
        map.put("orange", 3);
        map.put("blue", 4);
        map.put("black", 5);

        map.put("weiss", 1);
        map.put("rot", 2);
        map.put("orange", 3);
        map.put("blau", 4);
        map.put("scwarz", 5);
    }

    public int getId(String name) {
        return map.get(name);
    }

}  // END SleeveColorNameToIdConverter
