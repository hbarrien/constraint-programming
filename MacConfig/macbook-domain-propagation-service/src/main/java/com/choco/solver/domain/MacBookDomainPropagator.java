package com.choco.solver.domain;

import com.choco.solver.constants.ConstraintModelNames;
import com.choco.solver.constants.Symbols;
import com.choco.solver.converters.*;
import com.choco.solver.interfaces.DomainPropagator;
import com.choco.solver.interfaces.IdToNameConverter;
import com.choco.solver.interfaces.NameToIdConverter;
import org.chocosolver.solver.Model;
import org.chocosolver.solver.variables.IntVar;
import org.chocosolver.solver.variables.SetVar;
import org.springframework.stereotype.Component;

/*
 * MacBookDomainPropagator
 *
 * Creation date:
 * 2023-04-05
 *
 * Author:
 * Herbert Barrientos
 *
 * Description:
 * Given:
 *   - a set of variables (aka decision variables) defining configuration options for a MacBook computer,
 *   - a set of domains (one for each decision variable) defining all possible values a variable can take,
 *   - a set of constraints placed on the decision variables, and
 *   - a set of parameters (one for each decision variable) containing user-selected values from the domains,
 * the purpose of this class is to apply all constraints, based on the parameter values, in order to filter
 * out domain values. The filtering process is known as "propagation."
 *
 * The general process is as follows:
 *   - a user selects a domain value for a decision variable in a UI client, say "model"
 *   - the selected <decision variable, domain value> pair is sent to this service as a parameter in symbolic
 *     representation form, that is, as a human understandable object such as model = air, or model = pro
 *   - the received parameter value is converted to an integer representation
 *   - at this point, every parameter must have one of two values:
 *       - -1, meaning a domain value for the corresponding decision variable was not selected
 *       - >0, the corresponding domain value for the selected decision variable
 *   - a constraint programming (CP) based model is created
 *   - next, the CP model's decision variables are set as follows:
 *       - if the parameter's value is >0, the decision variable assumes that value, i.e., the "fixed" value
 *       - otherwise, it assumes the set of its corresponding domain values
 *   - next, the CP model's constraints are set
 *   - the following step is to execute the CP model's propagation method
 *   - once the propagation process is finished, the domains of the affected decision variables are filtered
 *   - by default, a post-propagation process takes place:
 *       - all fixed values are removed from the corresponding decision variables
 *       - the affected decision variables are reset with their corresponding domain values
 *   - output:
 *       - if all constraints are successfully applied, a json output structure is created, containing the decision
 *         variables with their filtered (i.e., propagated) values. During this process, domain values are converted
 *         back from integer representation to symbolic representation form. The json structure is sent back to the client
 *       - if at least one constraint fails, a json error message is sent back to the client
 *
 * Caveats:
 *   - domain values: given that constraints heavily depend on domain values for their calculations, these values must
 *     therefore be defined and controlled within this class
 *
 *   - constraints: these are user-defined restriction rules. Any change to these rules (e.g., modifying an existing
 *     constraint, or adding/deleting constraints) means modification to the constraint definitions herein
 *
 *  Notes:
 *   - output: there are two ways to format the output:
 *       a) either with post-propagated decision variables, or
 *       b) decision variables with their fixed values
 *     It's up to the client to decide which output format best fits their needs. In order to provide ths flexibility,
 *     an extra boolean parameter, called "pp" standing for post propagation, may also be be sent to this service by the client:
 *       - if pp = true, format a) is applied
 *       - if pp = false, format b) is applied
 *
 *   - CP solver: this implementation uses choco (https://choco-solver.org/)
 *
 * Next steps:
 *   - provide explanations: CP-based configuration models should provide explanations to the client of the actions taken,
 *     especially in the case of error conditions
 */

@Component
public class MacBookDomainPropagator implements DomainPropagator {

    // *** CONSTANTS ***
    private final Boolean DEBUGGING = false;
    private final String JSON_ERROR_MESSAGE = "{\"error\": \"InvalidSelection\"}";

    // *** DOMAINS ***
    private final int[] MACMODEL_DOMAIN = new int[]{1,2,3};              // Model: [Air=1, Book=2, Pro=3]
    private final int[] SCREEN_DOMAIN   = new int[]{11,13,15};           // Screen: [11, 13, 15]
    private final int[] CPU_DOMAIN      = new int[]{1,2,3};              // CPU: [i3=1, i5=2, i7=3]
    private final int[] CLOCK_DOMAIN    = new int[]{1,2,3,4,5,6,7};      // Clock: [1.4=1, 1.7=2, 2.5=3, 2.6=4, 2.8=5, 2.9=6, 3.0=7]
    private final int[] RAM_DOMAIN      = new int[]{4,8,16,32};          // RAM: [4, 8, 16, 32]
    private final int[] HD_1_DOMAIN     = new int[]{128,256,512,1024};   // HD-1: [128, 256, 512, 1024]
    private final int[] HD_2_DOMAIN     = new int[]{0,128,256,512,1024}; // HD-2: [0, 128, 256, 512, 1024]
    private final int[] COLOR_DOMAIN    = new int[]{1,2,3};              // Color: [black=1, grey=2, silver=3]
    private final int[] ADDON_DOMAIN    = new int[]{1,2,3,4,5,6};        // Possible values: [mouse=1, sleeve=2, giga=3, vga=4, dvi=5, ear=6]
    private final int[] RETINA_DOMAIN   = new int[]{0,1};                // Retina: [0, 1]
    private final int[] SSD_DOMAIN      = new int[]{0,1};                // SSD: [0, 1]
    private final int[] DVD_DOMAIN      = new int[]{0,1};                // DVD: [0, 1]
    private final int[] SLEEVE_COLOR_DOMAIN = new int[]{0,1,2,3,4,5};     // SleeveColor: [none=0, white=1, red=2, orange=3, blue=4, black=5]
    private final int[] MAX_ADDONS_ALLOWED_DOMAIN       = new int[]{3,4};
    private final int[] MORE_ADDONS_THAN_ALLOWED_DOMAIN = new int[]{0,1};
    private final int[] ARE_VGA_AND_DVI_TOGETHER_DOMAIN = new int[]{0,1};

    // *** PARAMETERS ***
    private int macModelParam;
    private int screenParam;
    private int cpuParam;
    private int clockParam;
    private int ramParam;
    private int hd_1Param;
    private int hd_2Param;
    private int colorParam;
    private int sleeveColorParam;
    private int retinaParam;
    private int ssdParam;
    private int dvdParam;
    private int[] addonsParam;

    // *** DECISION VARIABLES ***
    private IntVar macModel;
    private IntVar screen;
    private IntVar cpu;
    private IntVar clock;
    private IntVar ram;
    private IntVar hd_1;
    private IntVar hd_2;
    private IntVar color;
    private IntVar sleeveColor;
    private IntVar retina;
    private IntVar ssd;
    private IntVar dvd;
    private SetVar addons;
    private IntVar maxAddonsAllowed;
    private IntVar moreAddonsThanMaxAllowed;
    private IntVar areVgaAndDviTogether;

    // *** PROPAGATION MODEL ***
    private Model model;

    // *** KEY-VALUE CONVERTERS ***
    private final NameToIdConverter modelNameToIdConverter;
    private final NameToIdConverter cpuNameToIdConverter;
    private final NameToIdConverter colorNameToIdConverter;
    private final NameToIdConverter clockNameToIdConverter;
    private final NameToIdConverter sleeveColorNameToIdConverter;
    private final NameToIdConverter addonNameToIdConverter;

    // *** OUTPUT DATA CONVERTERS ***
    private final IdToNameConverter modelIdToNameConverter;
    private final IdToNameConverter colorIdToNameConverter;
    private final IdToNameConverter clockIdToNameConverter;
    private final IdToNameConverter cpuIdToNameConverter;
    private final IdToNameConverter sleeveColorIdToNameConverter;
    private final IdToNameConverter addOnIdToNameConverter;

    // *** CONSTRUCTORS ***
    public MacBookDomainPropagator(ModelNameToIdConverter modelNameToIdConverter,
                                   CpuNameToIdConverter cpuNameToIdConverter,
                                   ColorNameToIdConverter colorNameToIdConverter,
                                   ClockNameToIdConverter clockNameToIdConverter,
                                   SleeveColorNameToIdConverter sleeveColorNameToIdConverter,
                                   AddonNameToIdConverter addonNameToIdConverter,
                                   ModelIdToNameConverter modelIdToNameConverter,
                                   ColorIdToNameConverter colorIdToNameConverter,
                                   ClockIdToNameConverter clockIdToNameConverter,
                                   CpuIdToNameConverter cpuIdToNameConverter,
                                   SleeveColorIdToNameConverter sleeveColorIdToNameConverter,
                                   AddonIdToNameConverter addOnIdToNameConverter
                            ) {

        this.modelNameToIdConverter = modelNameToIdConverter;
        this.cpuNameToIdConverter   = cpuNameToIdConverter;
        this.colorNameToIdConverter = colorNameToIdConverter;
        this.clockNameToIdConverter = clockNameToIdConverter;
        this.sleeveColorNameToIdConverter = sleeveColorNameToIdConverter;
        this.addonNameToIdConverter = addonNameToIdConverter;
        this.modelIdToNameConverter = modelIdToNameConverter;
        this.colorIdToNameConverter = colorIdToNameConverter;
        this.clockIdToNameConverter = clockIdToNameConverter;
        this.cpuIdToNameConverter = cpuIdToNameConverter;
        this.sleeveColorIdToNameConverter = sleeveColorIdToNameConverter;
        this.addOnIdToNameConverter = addOnIdToNameConverter;

        this.init();

    }  // END MacBookDomainPropagator

    // *** INITIALIZING ***
    private void init() {

        // *** PARAMETERS ***
        macModelParam = -1;
        screenParam = -1;
        cpuParam = -1;
        clockParam = -1;
        ramParam = -1;
        hd_1Param = -1;
        hd_2Param = -1;
        colorParam = -1;
        sleeveColorParam = -1;
        retinaParam = -1;
        ssdParam = -1;
        dvdParam = -1;
        addonsParam = new int[]{};

        // *** DECISION VARIABLES ***
        macModel = null;
        screen = null;
        cpu = null;
        clock = null;
        ram = null;
        hd_1 = null;
        hd_2 = null;
        color = null;
        sleeveColor = null;
        retina = null;
        ssd = null;
        dvd = null;
        addons = null;
        maxAddonsAllowed = null;
        moreAddonsThanMaxAllowed = null;
        areVgaAndDviTogether = null;

        // *** PROPAGATION MODEL ***
        this.model = new Model(ConstraintModelNames.MODEL_NAME);

    }  // END init

    private void setParams(String input) {

        final int KEY_POS   = 0;
        final int VALUE_POS = 1;

        if (input.equalsIgnoreCase(Symbols.EMPTY_STRING))
            return;

        String[] parms = input.split(Symbols.COMMA);

        for (String parm : parms) {

            String[] keyValueParm = parm.split(Symbols.EQUAL);

            if (keyValueParm[VALUE_POS].equalsIgnoreCase(ConstraintModelNames.NONE))
                continue;

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.MODEL)) {
                macModelParam = modelNameToIdConverter.getId(keyValueParm[VALUE_POS]);
                continue;
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.SCREEN)) {
                screenParam = Integer.valueOf(keyValueParm[VALUE_POS]);
                continue;
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.CPU)) {
                cpuParam = cpuNameToIdConverter.getId(keyValueParm[VALUE_POS]);
                continue;
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.CLOCK)) {
                clockParam = clockNameToIdConverter.getId(keyValueParm[VALUE_POS]);
                continue;
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.RAM)) {
                ramParam = Integer.valueOf(keyValueParm[VALUE_POS]);
                continue;
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.HD_1)) {
                hd_1Param = Integer.valueOf(keyValueParm[VALUE_POS]);
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.HD_2)) {
                hd_2Param = Integer.valueOf(keyValueParm[VALUE_POS]);
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.COLOR)) {
                colorParam = colorNameToIdConverter.getId(keyValueParm[VALUE_POS]);
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.SLEEVE_COLOR)) {
                sleeveColorParam = sleeveColorNameToIdConverter.getId(keyValueParm[VALUE_POS]);
            }

            if (keyValueParm[KEY_POS].equalsIgnoreCase(ConstraintModelNames.ADDONS)) {

                String[] selectedAddons = keyValueParm[VALUE_POS].split(Symbols.SEMI_COLON);
                int[] selectedAddonIds = new int[selectedAddons.length];

                for (int i = 0; i < selectedAddons.length; i++)
                    selectedAddonIds[i] = this.addonNameToIdConverter.getId(selectedAddons[i]);

                addonsParam = selectedAddonIds;

            }  // END if

        }  // END for

    }  // END setParams

    private void setDecisionVariables() {

        if (macModelParam < 0) macModel = model.intVar(ConstraintModelNames.MAC_MODEL, MACMODEL_DOMAIN);
        else macModel = model.intVar(ConstraintModelNames.MAC_MODEL, new int[]{macModelParam});

        if (screenParam < 0) screen = model.intVar(ConstraintModelNames.SCREEN, SCREEN_DOMAIN);
        else screen = model.intVar(ConstraintModelNames.SCREEN, new int[]{screenParam});

        if (cpuParam < 0 ) cpu = model.intVar(ConstraintModelNames.CPU, CPU_DOMAIN);
        else cpu = model.intVar(ConstraintModelNames.CPU, new int[]{cpuParam});

        if (clockParam < 0) clock = model.intVar(ConstraintModelNames.CLOCK, CLOCK_DOMAIN);
        else clock = model.intVar(ConstraintModelNames.CLOCK, new int[]{clockParam});

        if (ramParam < 0 ) ram = model.intVar(ConstraintModelNames.RAM, RAM_DOMAIN);
        else ram = model.intVar(ConstraintModelNames.RAM, new int[]{ramParam});

        if (hd_1Param < 0) hd_1 = model.intVar(ConstraintModelNames.HD_1, HD_1_DOMAIN);
        else hd_1 = model.intVar(ConstraintModelNames.HD_1, new int[]{hd_1Param});

        if (hd_2Param < 0) hd_2 = model.intVar(ConstraintModelNames.HD_2, HD_2_DOMAIN);
        else hd_2 = model.intVar(ConstraintModelNames.HD_2, new int[]{hd_2Param});

        if (colorParam < 0 ) color = model.intVar(ConstraintModelNames.COLOR, COLOR_DOMAIN);
        else color = model.intVar(ConstraintModelNames.COLOR, new int[]{colorParam});

        if (sleeveColorParam < 0 ) sleeveColor = model.intVar(ConstraintModelNames.SLEEVE_COLOR, SLEEVE_COLOR_DOMAIN);
        else sleeveColor = model.intVar(ConstraintModelNames.SLEEVE_COLOR, new int[]{sleeveColorParam});

        if (retinaParam < 0) retina = model.intVar(ConstraintModelNames.RETINA, RETINA_DOMAIN);
        else retina = model.intVar(ConstraintModelNames.RETINA, new int[]{retinaParam});

        if (ssdParam < 0) ssd = model.intVar(ConstraintModelNames.SSD, SSD_DOMAIN);
        else ssd = model.intVar(ConstraintModelNames.SSD, new int[]{ssdParam});

        if (dvdParam < 0) dvd = model.intVar(ConstraintModelNames.DVD, DVD_DOMAIN);
        else dvd = model.intVar(ConstraintModelNames.DVD, new int[]{dvdParam});

        addons = model.setVar(ConstraintModelNames.ADDONS, addonsParam);
        maxAddonsAllowed = model.intVar(ConstraintModelNames.MAX_ADDONS_ALLOWED, MAX_ADDONS_ALLOWED_DOMAIN);
        moreAddonsThanMaxAllowed = model.intVar(ConstraintModelNames.MORE_ADDONS_THAN_MAX_ALLOWED, MORE_ADDONS_THAN_ALLOWED_DOMAIN);
        areVgaAndDviTogether = model.intVar(ConstraintModelNames.ARE_VGA_ANDDVI_TOGETHER, ARE_VGA_AND_DVI_TOGETHER_DOMAIN);

    }  // END setDecisionVariables

    private void setConstraints() {

        // % Screen 15 nur mit Model Pro: [Air=1, Book=2, Pro=3]
        // VERIFICATION 1 (Andreas): CONSTRAINT: Screen 15 nur mit Model Pro: bedeutet, dass
        //    a) Model Pro nur Screen 15 haben kann, oder
        //    b) Model Pro alle Screens 11, 13, 15 haben kann?
        // [11:07] Liesche, Andreas
        //    b) ist richtig. Nur Model Pro kann Screen 15 haben. Book und Air können nicht Screen 15 haben
        model.ifThen(
                model.arithm(macModel, Symbols.NOT_EQUAL, 3),
                model.member(screen, new int[]{11,13})
        );

        // % RAM 32 nur mit Model Pro und CPU i7: cpu: [i3=1, i5=2, i7=3], ram: [4, 8, 16, 32]
        // VERIFICATION 2 (Andreas):
        // Frage: CONSTRAINT: "RAM 32 nur mit Model Pro und CPU i7"
        // bedeutet, dass wenn (model==Pro) && (cpu==i7),
        //    - a) ram kann NUR Wert 32 annehmen, oder
        //    - b) ram kann jeden beliebigen Wert aus der Domäne {4, 8, 16, 32} annehmen?
        // [2023-03-20 16:53] Liesche, Andreas
        //      b) und nur wenn model=pro und cpu=i7 dann ist ram=32 erlaubt
        // [2023-03-20 16:54] Liesche, Andreas
        // das liest sich so: "RAM 32 ist nur erlaubt mit Model Pro und CPU i7"
        //
        // it is therefore assumed that:
        //    - if the OR-condition holds, ram in {4, 8, 16}
        //    - if the OR-condition does not hold (i.e., ((macModel == 3) && (cpu == 3))),
        //      ram is not constrained --that is, ram in {4, 8, 16, 32}
        //      Rationale: ((macModel == 3) && (cpu == 3)) --> ram in {4,8,16,32} (unconstrained, i.e. nothing to do)
        //                What needs to be constrained is when (ram == 32) does NOT apply. That is:
        //                !((macModel == 3) && (cpu == 3)) --> {4,8,16} <==>
        //                !(macModel == 3) || !(cpu == 3)  --> {4,8,16} <==>
        //                 (macModel != 3) ||  (cpu != 3)  --> {4,8,16}
        model.ifThen(
                model.or(
                        model.arithm(macModel, Symbols.NOT_EQUAL, 3),
                        model.arithm(cpu, Symbols.NOT_EQUAL, 3)),
                model.member(ram, new int[]{4,8,16})
        );

        // % SSD nur mit maximal Storage 512
        model.ifThenElse(
                model.arithm(hd_1, Symbols.LESS_THAN_OR_EQUAL, 512),
                model.arithm(ssd, Symbols.EQUAL, 1),
                model.arithm(ssd, Symbols.EQUAL, 0)
        );

        // % Clock 3.0 nur mit mindestens 8 RAM: ram: [4, 8, 16, 32], clock: [1.4=1, 1.7=2, 2.5=3, 2.6=4, 2.8=5, 2.9=6, 3.0=7]
        // VERIFICATION 3 (Following VERIFICATION 2...): it is assumed that:
        //    - if (ram >= 8), clock in {1,2,3,4,5,6,7} (unconstrained, i.e. nothing to do)
        //      What needs to be constrained is when (clock == 7) does NOT apply. That is:
        //      when (ram < 8), clock in {1,2,3,4,5,6}
        model.ifThen(
                model.arithm(ram, Symbols.LESS_THAN, 8),
                model.member(clock, new int[]{1,2,3,4,5,6})
        );

        // % Model Air nur maximal mit Clock 2.6 und RAM 16: clock: [1.4=1, 1.7=2, 2.5=3, 2.6=4, 2.8=5, 2.9=6, 3.0=7], ram: [4, 8, 16, 32]
        model.and(
                model.arithm(macModel, Symbols.EQUAL, 1),
                model.arithm(clock, Symbols.LESS_THAN_OR_EQUAL, 4),
                model.arithm(ram, Symbols.LESS_THAN_OR_EQUAL, 16)
        );

        // % Retina nicht mit Screen 11
        model.ifThenElse(
                model.arithm(screen, Symbols.EQUAL, 11),
                model.arithm(retina, Symbols.EQUAL, 0),
                model.arithm(retina, Symbols.EQUAL, 1)
        );

        // % DVD nicht mit SSD und nicht für Model Air
        model.ifThenElse(
                model.and(
                        model.arithm(macModel, Symbols.EQUAL, 1),
                        model.arithm(ssd, Symbols.EQUAL, 1)
                ),
                model.arithm(dvd, Symbols.EQUAL, 0),
                model.arithm(dvd, Symbols.EQUAL, 1)
        );

        // % Zweite Platte nicht mit DVD oder nicht ohne SSD
        model.ifThenElse(
                model.or(
                        model.arithm(dvd, Symbols.EQUAL, 1),
                        model.arithm(ssd, Symbols.EQUAL, 0)
                ),
                model.arithm(hd_2, Symbols.EQUAL, 0),
                model.member(hd_2, new int[]{128,256,512,1024})
        );

        // % addons is a subset of ADDONS
        // % Alle Addons müssen verschieden sein:
        model.allDifferent(addons).post();

        // % Maximal 3 Addons sind möglich OR Je ein Addon mehr für RAM >16 oder HD >256: ram: [4, 8, 16, 32]
        model.ifThenElse(
                model.or(
                        model.arithm(ram, Symbols.GREATER_THAN, 16),
                        model.arithm(hd_1, Symbols.GREATER_THAN, 256),
                        model.arithm(hd_2, Symbols.GREATER_THAN, 256)),
                model.arithm(maxAddonsAllowed, Symbols.EQUAL, 4),
                model.arithm(maxAddonsAllowed, Symbols.EQUAL, 3)
        );

        model.ifThenElse(
                model.arithm(maxAddonsAllowed, Symbols.LESS_THAN, addonsParam.length),
                model.arithm(moreAddonsThanMaxAllowed, Symbols.EQUAL, 1),
                model.arithm(moreAddonsThanMaxAllowed, Symbols.EQUAL, 0)
        );

        // % Addon Sleeve erfordert SleeveColor: [mouse=1, sleeve=2, giga=3, vga=4, dvi=5, ear=6], [none=0, white=1, red=2, orange=3, blue=4, black=5]
        model.ifThenElse(
                model.member(2, addons),
                model.member(sleeveColor, new int[]{1,2,3,4,5}),
                model.arithm(sleeveColor, Symbols.EQUAL, 0)
        );

        // % Addon VGA nicht mit Addon DVI: addons: [none=0, mouse=1, sleeve=2, giga=3, vga=4, dvi=5, ear=6]
        model.ifThenElse(
                model.and(
                        model.member(4, addons),
                        model.member(5, addons)
                ),
                model.arithm(areVgaAndDviTogether, Symbols.EQUAL, 1),
                model.arithm(areVgaAndDviTogether, Symbols.EQUAL, 0)
        );

    }  // END setConstraints

    // *** POST-PROPAGATION ***
    private void postPropagate() {

        if (macModelParam > 0)
            macModel = model.intVar("macModel", MACMODEL_DOMAIN);

        if (screenParam > 0)
            screen = model.intVar(ConstraintModelNames.SCREEN, SCREEN_DOMAIN);

        if (cpuParam > 0 )
            cpu = model.intVar(ConstraintModelNames.CPU, CPU_DOMAIN);

        if (clockParam > 0)
            clock = model.intVar(ConstraintModelNames.CLOCK, CLOCK_DOMAIN);

        if (ramParam > 0 )
            ram = model.intVar(ConstraintModelNames.RAM, RAM_DOMAIN);

        if (hd_1Param > 0)
            hd_1 = model.intVar(ConstraintModelNames.HD_1, HD_1_DOMAIN);

        if (hd_2Param > 0)
            hd_2 = model.intVar(ConstraintModelNames.HD_2, HD_2_DOMAIN);

        if (colorParam > 0 )
            color = model.intVar(ConstraintModelNames.COLOR, COLOR_DOMAIN);

        if (sleeveColorParam > 0 )
            sleeveColor = model.intVar(ConstraintModelNames.SLEEVE_COLOR, SLEEVE_COLOR_DOMAIN);

        if (retinaParam > 0)
            retina = model.intVar(ConstraintModelNames.RETINA, RETINA_DOMAIN);

        if (ssdParam > 0)
            ssd = model.intVar(ConstraintModelNames.SSD, SSD_DOMAIN);

        if (dvdParam > 0)
            dvd = model.intVar(ConstraintModelNames.DVD, DVD_DOMAIN);

    }  // END postPropagate

    // *** OUTPUT ***
    private String createoutput() {

        // NOTE: This method can later be improved by using Jackson or some other Json framework
        StringBuilder response = new StringBuilder();

        response.append(Symbols.LEFT_CURLY_BRACKET);

        // "\"model\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.MODEL); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertJsonIdsToNames(convertDomainNotationToJson(macModel.toString().split(Symbols.CHOCO_DIVIDER)[1]), modelIdToNameConverter));
        response.append(Symbols.COMMA);

        // "\"screen\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.SCREEN); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(screen.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"cpu\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.CPU); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertJsonIdsToNames(convertDomainNotationToJson(cpu.toString().split(Symbols.CHOCO_DIVIDER)[1]), cpuIdToNameConverter));
        response.append(Symbols.COMMA);

        // "\"clock\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.CLOCK); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertJsonIdsToNames(convertDomainNotationToJson(clock.toString().split(Symbols.CHOCO_DIVIDER)[1]), clockIdToNameConverter));
        response.append(Symbols.COMMA);

        // "\"ram\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.RAM); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(ram.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"hd_1\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.HD_1); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(hd_1.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"hd_2\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.HD_2); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(hd_2.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"color\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.COLOR); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertJsonIdsToNames(convertDomainNotationToJson(color.toString().split(Symbols.CHOCO_DIVIDER)[1]), colorIdToNameConverter));
        response.append(Symbols.COMMA);

        // "\"sleeveColor\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.SLEEVE_COLOR); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertJsonIdsToNames(convertDomainNotationToJson(sleeveColor.toString().split(Symbols.CHOCO_DIVIDER)[1]), sleeveColorIdToNameConverter));
        response.append(Symbols.COMMA);

        // "\"retina\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.RETINA); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(retina.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"ssd\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.SSD); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(ssd.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"dvd\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.DVD); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(dvd.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"maxAddonsAllowed\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.MAX_ADDONS_ALLOWED); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(maxAddonsAllowed.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"moreAddonsThanMaxAllowed\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.MORE_ADDONS_THAN_MAX_ALLOWED); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(moreAddonsThanMaxAllowed.toString().split(Symbols.CHOCO_DIVIDER)[1]));
        response.append(Symbols.COMMA);

        // "\"areVgaAndDviTogether\": "
        response.append(Symbols.DOUBLE_QUOTES); response.append(ConstraintModelNames.ARE_VGA_ANDDVI_TOGETHER); response.append(Symbols.DOUBLE_QUOTES); response.append(Symbols.COLON_SPACE);
        response.append(convertDomainNotationToJson(areVgaAndDviTogether.toString().split(Symbols.CHOCO_DIVIDER)[1]));

        response.append(Symbols.RIGHT_CURLY_BRACKET);

        return response.toString();

    }  // END createoutput

    // *** MAIN ***
    public String propagate(String input, Boolean doPostPropagation) {

        String output;

        try {
            this.setParams(input);
            this.setDecisionVariables();
            this.setConstraints();

            model.getSolver().propagate();

            if (doPostPropagation)
                this.postPropagate();

            output = createoutput();

        } catch (Exception e) {

            output = JSON_ERROR_MESSAGE;

        } finally {

            // Clean up
            this.init();

        }  // // END try

        if (DEBUGGING) {
            System.out.println(model.toString());
            System.out.println(createoutput());
        }

        return output;

    }  // END propagate

    // *** AUXILIARY ***
    private String convertDomainNotationToJson(String value) {

        if (!value.contains(Symbols.LEFT_CURLY_BRACKET)) return value;

        StringBuilder out = new StringBuilder(Symbols.LEFT_SQUARE_BRACKET);
        String restValues = value.substring(1, value.length()-1);

        if (!value.contains(Symbols.ELLIPSE)) {
            out.append(restValues).append(Symbols.RIGHT_SQUARE_BRACKET);
            return out.toString();
        }

        String[] values = restValues.split(Symbols.COMMA);

        for (int i = 0; i < values.length; i++) {

            String v = values[i];

            if (!v.contains(Symbols.ELLIPSE)) {
                out.append(v);
                if (i < values.length-1) out.append(Symbols.COMMA);
                continue;
            }

            String[] bounds = v.split(Symbols.ELLIPSE_REGEX);

            int lb = Integer.valueOf(bounds[0]);
            int ub = Integer.valueOf(bounds[1]);

            out.append(String.valueOf(lb)).append(Symbols.COMMA);
            String seq = Symbols.EMPTY_STRING;

            for (int j = (lb+1); j <= ub; j++) {

                seq = seq + (String.valueOf(j));
                if (j < ub) seq = seq + Symbols.COMMA;

            }  // END for

            out.append(seq);
            if (i < values.length-1) out.append(Symbols.COMMA);

        }  // END for

        out.append(Symbols.RIGHT_SQUARE_BRACKET);
        return out.toString();

    }  // END convertDomainNotationToJson

    private String convertJsonIdsToNames(String json, IdToNameConverter converter) {

        if (!json.contains(Symbols.LEFT_SQUARE_BRACKET)) return (Symbols.DOUBLE_QUOTES + converter.getName(Integer.valueOf(json)) + Symbols.DOUBLE_QUOTES);

        StringBuilder jsonWithNames = new StringBuilder(Symbols.LEFT_SQUARE_BRACKET);

        String[] ids = json.substring(1, json.length()-1).split(Symbols.COMMA);

        for (int i = 0; i < ids.length; i++) {

            jsonWithNames.append(Symbols.DOUBLE_QUOTES).append(converter.getName(Integer.valueOf(ids[i]))).append(Symbols.DOUBLE_QUOTES);
            if (i < ids.length-1) jsonWithNames.append(Symbols.COMMA);

        }  // END for

        jsonWithNames.append(Symbols.RIGHT_SQUARE_BRACKET);

        return jsonWithNames.toString();

    }  // END convertJsonIdsToNames

}  // END MacBookDomainPropagator
