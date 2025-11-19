package com.choco.solver.controllers;

import com.choco.solver.constants.ConstraintModelNames;
import com.choco.solver.constants.Symbols;
import com.choco.solver.domain.MacBookDomainPropagator;
import com.choco.solver.interfaces.DomainPropagator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/")
public class MacBookDomainPropagationController {

    private DomainPropagator macBookDomainPropagator;

    public MacBookDomainPropagationController(MacBookDomainPropagator domainPropagator) {
        this.macBookDomainPropagator = domainPropagator;
    }

    @GetMapping("/propagatedDomains/")
    public String getDomains() {

        // Note: Post-propagation is not needed since there are no selected variables
        return macBookDomainPropagator.propagate(Symbols.EMPTY_STRING, false);

    }  // END getPropagatedDomains

    @GetMapping("/propagatedDomains")
    public String getPropagatedDomains(@RequestParam(required=true) Map<String,String> parms) {

        String variableName;
        StringBuilder input = new StringBuilder();

        for (int i = 0; i < Symbols.NUMBER_VARIABLES; i++) {

            switch (i) {

                case 0: variableName = ConstraintModelNames.MODEL;
                break;

                case 1: variableName = ConstraintModelNames.SCREEN;
                break;

                case 2: variableName = ConstraintModelNames.CPU;
                break;

                case 3: variableName = ConstraintModelNames.CLOCK;
                break;

                case 4: variableName = ConstraintModelNames.RAM;
                break;

                case 5: variableName = ConstraintModelNames.HD_1;
                break;

                case 6: variableName = ConstraintModelNames.HD_2;
                break;

                case 7: variableName = ConstraintModelNames.COLOR;
                break;

                case 8: variableName = ConstraintModelNames.SLEEVE_COLOR;
                break;

                case 9: variableName = ConstraintModelNames.RETINA;
                break;

                case 10: variableName = ConstraintModelNames.SSD;
                break;

                case 11: variableName = ConstraintModelNames.DVD;
                break;

                case 12: variableName = ConstraintModelNames.ADDONS;
                break;

                default: continue;

            }  // END switch

            if (parms.get(variableName) != null) {

                input.append(variableName).append(Symbols.EQUAL).append(parms.get(variableName));
                if (i < parms.size()) input.append(Symbols.COMMA);
            }

        }  // END for

        Boolean doPostpropagation = true;
        if (parms.get(Symbols.POST_PROPAGATION) != null)
            doPostpropagation = Boolean.valueOf(parms.get(Symbols.POST_PROPAGATION));

        return macBookDomainPropagator.propagate(input.toString(), doPostpropagation);

    }  // END getPropagatedDomains

}  // END MacBookDomainPropagationController
