package com.jerry.pet;
final class AirGestureGateTest {
    public static void main(String[] args){
        var h=new AirGestureGate(AirGestureGate.Pattern.HOVER);
        expect(!h.sample(true,0)&&!h.sample(false,1200)); // started covered
        expect(!h.sample(true,1400)&&!h.sample(true,1600)&&h.sample(false,2400));
        expect(!h.sample(true,2500)&&!h.sample(false,2700));
        expect(!h.sample(true,2800)&&!h.sample(false,5600)); // pocket, not a hover
        var w=new AirGestureGate(AirGestureGate.Pattern.DOUBLE_WAVE);
        expect(!w.sample(false,0)&&!w.sample(true,120)&&!w.sample(false,280));
        expect(!w.sample(true,465)&&w.sample(false,660));
        expect(!w.sample(true,700)&&!w.sample(false,735)); // reject bounce
        expect(!w.sample(true,1000)&&!w.sample(false,1250));
        expect(!w.sample(true,2120)&&!w.sample(false,2310)); // expired pair
        expect(!w.sample(true,2290)); // old event ignored
        expect(AirGestureGate.near(0,5)&&!AirGestureGate.near(5,5));
        expect(!AirGestureGate.near(-1,4)&&!AirGestureGate.near(Float.NaN,5)&&!AirGestureGate.near(0,0));
        System.out.println("Proximity gestures: deliberate hover and double wave, initial cover, pocket hold, bounce and timeout");
    }
    private static void expect(boolean pass){if(!pass)throw new AssertionError();}
}
