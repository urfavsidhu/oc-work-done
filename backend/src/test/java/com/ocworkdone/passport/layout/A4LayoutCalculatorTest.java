package com.ocworkdone.passport.layout;

import com.ocworkdone.passport.domain.PhotoPreset;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class A4LayoutCalculatorTest {
    private final A4LayoutCalculator calculator = new A4LayoutCalculator();
    private final LayoutConfig defaults = LayoutConfig.defaults();
    private BigDecimal mm(String value) { return new BigDecimal(value); }
    private LayoutConfig config(int dpi, int perRow, BigDecimal hGap, BigDecimal vGap, BigDecimal top, BigDecimal bottom, BigDecimal side, PaperSize paper, PhotoPreset preset) {
        return new LayoutConfig(paper, preset, dpi, perRow, hGap, vGap, top, bottom, side);
    }
    private LayoutConfig withPerRow(int perRow) { return config(300,perRow,mm("3"),mm("3"),mm("10"),mm("10"),mm("5"),PaperSize.a4Portrait(),PhotoPreset.defaultPassport()); }

    @Test void defaultsMatchRequiredRowMarginsAndCapacity() {
        LayoutResult result=calculator.calculate(25,defaults);
        assertEquals(mm("187"),result.rowWidthMillimeters());
        assertEquals(5,result.maximumColumnCapacity()); assertEquals(5,result.maximumRowCapacity()); assertEquals(25,result.maximumPhotoCapacity());
        assertEquals(mm("5"),result.placements().getFirst().xMillimeters());
        assertEquals(mm("18"),defaults.paperSize().widthMillimeters()
                .subtract(result.placements().getFirst().xMillimeters()).subtract(result.rowWidthMillimeters()));
        assertEquals(5,result.placements().stream().filter(p->p.row()==0).count());
        assertEquals(5,result.placements().stream().filter(p->p.row()==4).count());
        assertTrue(result.remainingBottomMillimeters().compareTo(defaults.minimumBottomMarginMm())>=0);
    }

    @Test void leftAlignsOnePhotoAndEachIncompleteFinalRow() {
        LayoutResult one=calculator.calculate(1,defaults);
        assertEquals(mm("5"),one.placements().getFirst().xMillimeters());
        assertEquals(mm("170"),one.remainingWidthMillimeters());
        LayoutResult partial=calculator.calculate(7,defaults);
        var finalRow=partial.placements().stream().filter(p->p.row()==1).toList();
        assertEquals(2,finalRow.size()); assertEquals(mm("5"),finalRow.getFirst().xMillimeters());
        assertEquals(partial.placements().getFirst().xMillimeters(), finalRow.getFirst().xMillimeters());
    }

    @Test void usesExactFixedLeftCoordinatesForEveryCountFromOneThroughTwentyFive() {
        for (int count = 1; count <= 25; count++) {
            LayoutResult result = calculator.calculate(count, defaults);
            assertEquals(count, result.placements().size());
            for (int index = 0; index < count; index++) {
                PhotoPlacement placement = result.placements().get(index);
                int row = index / 5;
                int column = index % 5;
                BigDecimal x = mm("5").add(mm("38").multiply(BigDecimal.valueOf(column)));
                BigDecimal y = mm("10").add(mm("48").multiply(BigDecimal.valueOf(row)));
                assertEquals(row, placement.row(), "row for count " + count + ", photo " + index);
                assertEquals(column, placement.column(), "column for count " + count + ", photo " + index);
                assertEquals(x, placement.xMillimeters(), "x for count " + count + ", photo " + index);
                assertEquals(y, placement.yMillimeters(), "y for count " + count + ", photo " + index);
                assertEquals(A4LayoutCalculator.pixels(x, 300), placement.xPixels());
                assertEquals(A4LayoutCalculator.pixels(y, 300), placement.yPixels());
            }
        }
    }

    @Test void laysOutOneFullRowAndMultipleRowsTopAligned() {
        LayoutResult oneRow=calculator.calculate(5,defaults);
        assertEquals(118,oneRow.placements().getFirst().yPixels());
        LayoutResult twoRows=calculator.calculate(10,defaults);
        assertEquals(mm("10"),twoRows.placements().get(0).yMillimeters());
        assertEquals(mm("58"),twoRows.placements().get(5).yMillimeters());
    }

    @Test void rejectsOverflowAndRowsThatCannotFit() {
        LayoutValidationException overflow=assertThrows(LayoutValidationException.class,()->calculator.calculate(26,defaults));
        assertEquals("PHOTO_CAPACITY_EXCEEDED",overflow.code());
        assertEquals("ROW_DOES_NOT_FIT",assertThrows(LayoutValidationException.class,()->calculator.calculate(1,withPerRow(6))).code());
    }

    @Test void rejectsNegativeSpacingAndMarginsAndImpossibleMargins() {
        assertThrows(LayoutValidationException.class,()->withConfig(mm("-1"),mm("3"),mm("10"),mm("10"),mm("5")));
        assertThrows(LayoutValidationException.class,()->withConfig(mm("3"),mm("3"),mm("-1"),mm("10"),mm("5")));
        LayoutConfig impossible=withConfig(mm("3"),mm("3"),mm("250"),mm("50"),mm("5"));
        assertEquals("CONFIGURATION_DOES_NOT_FIT",assertThrows(LayoutValidationException.class,()->calculator.calculate(1,impossible)).code());
    }

    @Test void respectsZeroGapAndRejectsNegativeCounts() {
        LayoutConfig zeroGap=withConfig(mm("0"),mm("0"),mm("10"),mm("10"),mm("5"));
        assertTrue(calculator.calculate(5,zeroGap).placements().stream().allMatch(p->p.xPixels()>=0));
        assertEquals("NO_PHOTOS",assertThrows(LayoutValidationException.class,()->calculator.calculate(0,defaults)).code());
        assertEquals("NO_PHOTOS",assertThrows(LayoutValidationException.class,()->calculator.calculate(-1,defaults)).code());
    }

    @Test void worksAtOtherDpiAndWithOtherPresetSizes() {
        PhotoPreset small=new PhotoPreset("30x40","30 × 40",mm("30"),mm("40"),150);
        LayoutConfig custom=config(150,5,mm("2"),mm("2"),mm("8"),mm("8"),mm("5"),PaperSize.a4Portrait(),small);
        LayoutResult result=calculator.calculate(10,custom);
        assertEquals(6, result.maximumRowCapacity());
        assertEquals(A4LayoutCalculator.pixels(mm("30"),150),result.placements().getFirst().widthPixels());
        assertThrows(LayoutValidationException.class,()->config(300,5,mm("2"),mm("2"),mm("8"),mm("8"),mm("5"),PaperSize.a4Portrait(),small));
    }

    @Test void placementsNeverOverlapOrClipAndAllRowsShareTheirFixedLeftCoordinate() {
        LayoutResult layout=calculator.calculate(23,defaults);
        int sheetWidth=A4LayoutCalculator.pixels(defaults.paperSize().widthMillimeters(),defaults.dpi());
        int sheetHeight=A4LayoutCalculator.pixels(defaults.paperSize().heightMillimeters(),defaults.dpi());
        HashSet<String> locations=new HashSet<>();
        for(PhotoPlacement p:layout.placements()) {
            assertTrue(p.xPixels()>=0&&p.yPixels()>=0);
            assertTrue(p.xPixels()+p.widthPixels()<=sheetWidth); assertTrue(p.yPixels()+p.heightPixels()<=sheetHeight);
            assertTrue(locations.add(p.xPixels()+":"+p.yPixels()));
        }
        for(int row=0;row<5;row++) {
            int rowIndex=row;
            var placements=layout.placements().stream().filter(p->p.row()==rowIndex).toList();
            int left=placements.getFirst().xPixels();
            assertEquals(A4LayoutCalculator.pixels(defaults.minimumSideMarginMm(), defaults.dpi()), left);
            for(int i=1;i<placements.size();i++) assertTrue(placements.get(i).xPixels()>=placements.get(i-1).xPixels()+placements.get(i-1).widthPixels());
        }
    }

    private LayoutConfig withConfig(BigDecimal h,BigDecimal v,BigDecimal top,BigDecimal bottom,BigDecimal side) {
        return config(300,5,h,v,top,bottom,side,PaperSize.a4Portrait(),PhotoPreset.defaultPassport());
    }
}
