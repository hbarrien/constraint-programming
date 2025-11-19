package com.choco.solver.converters;

import com.choco.solver.interfaces.NameToIdConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class ClockNameToIdConverter implements NameToIdConverter {

    HashMap<String, Integer> map;

    public ClockNameToIdConverter() {

        map = new HashMap<String, Integer>();

        map.put("1.4", 1);
        map.put("1.7", 2);
        map.put("2.5", 3);
        map.put("2.6", 4);
        map.put("2.8", 5);
        map.put("2.9", 6);
        map.put("3.0", 7);
    }

    public int getId(String name) {
        return map.get(name);
    }

}  // END ClockNameToIdConverter
