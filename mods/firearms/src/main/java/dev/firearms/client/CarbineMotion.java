package dev.firearms.client;

/** Presentation-only springs, in seconds. No inventory, aim direction or damage authority. */
final class CarbineMotion {
    static final class Spring {
        final float frequency;
        float value,velocity;
        Spring(float frequency){this.frequency=frequency;}
        void step(float dt) {
            float c=velocity+frequency*value,decay=(float)Math.exp(-frequency*dt);
            value=(value+c*dt)*decay;
            velocity=(velocity-frequency*c*dt)*decay;
        }
        void kick(float displacement,float impulse){value+=displacement;velocity+=impulse;}
        void clear(){value=velocity=0;}
    }
    final Spring gun=new Spring(29),back=new Spring(38),camera=new Spring(24),lateral=new Spring(25);
    private int burst;
    private float sinceShot=1;
    void step(float dt){gun.step(dt);back.step(dt);camera.step(dt);lateral.step(dt);sinceShot+=dt;}
    void fire(float aim) {
        if(sinceShot>.3f)burst=0;
        // Immediate rearward impulse, a slightly slower muzzle lift, then one clean recovery.
        float control=1-.32f*aim;
        gun.kick(.24f*control,66*control);
        back.kick(.36f*(1-.25f*aim),48*(1-.25f*aim));
        camera.kick(.05f,34*(1-.25f*aim));
        float direction=switch(burst++%6){case 0->.7f;case 1->-.45f;case 2->.35f;case 3->-.65f;case 4->.5f;default->-.45f;};
        lateral.kick(.025f*direction,12*direction*(1-.45f*aim));
        sinceShot=0;
    }
    static float aimKick(boolean aiming){return aiming?.42f:.72f;}
    void clear(){gun.clear();back.clear();camera.clear();lateral.clear();burst=0;sinceShot=1;}
}
