package com.choco.solver.converters;

import com.choco.solver.interfaces.IdToNameConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

// Clock: [1.4=1, 1.7=2, 2.5=3, 2.6=4, 2.8=5, 2.9=6, 3.0=7]
@Component
public class ClockIdToNameConverter implements IdToNameConverter {

    HashMap<Integer, String> map;

    public ClockIdToNameConverter() {

        map = new HashMap<Integer, String>();

        map.put(1, "1.4");
        map.put(2, "1.7");
        map.put(3, "2.5");
        map.put(4, "2.6");
        map.put(5, "2.8");
        map.put(6, "2.9");
        map.put(7, "3.0");
    }

    public String getName(Integer id) {
        return map.get(id);
    }

}  // END ClockIdToNameConverter
