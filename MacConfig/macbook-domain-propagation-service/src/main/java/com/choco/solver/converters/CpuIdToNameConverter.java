package com.choco.solver.converters;

import com.choco.solver.interfaces.IdToNameConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class CpuIdToNameConverter implements IdToNameConverter {

    HashMap<Integer, String> map;

    public CpuIdToNameConverter() {

        map = new HashMap<Integer, String>();

        map.put(1, "i3");
        map.put(2, "i5");
        map.put(3, "i7");
    }

    public String getName(Integer id) {
        return map.get(id);
    }

}  // END CpuIdToNameConverter
