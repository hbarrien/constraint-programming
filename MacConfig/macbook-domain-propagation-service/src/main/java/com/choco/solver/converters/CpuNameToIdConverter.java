package com.choco.solver.converters;

import com.choco.solver.interfaces.NameToIdConverter;
import org.springframework.stereotype.Component;

import java.util.HashMap;

@Component
public class CpuNameToIdConverter implements NameToIdConverter {

    HashMap<String, Integer> map;

    public CpuNameToIdConverter() {

        map = new HashMap<String, Integer>();

        map.put("i3", 1);
        map.put("i5", 2);
        map.put("i7", 3);
    }

    public int getId(String name) {
        return map.get(name);
    }

}  // END CpuNameToIdConverter
