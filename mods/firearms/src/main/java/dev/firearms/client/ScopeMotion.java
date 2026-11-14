package dev.firearms.client;

/** Exact critically damped approach, preserving velocity when the user reverses input. */
final class ScopeMotion {
    float value,velocity;
    void step(float dt,boolean raised) {
        float target=raised?1:0,frequency=raised?20:26;
        float offset=value-target,c=velocity+frequency*offset,decay=(float)Math.exp(-frequency*dt);
        value=target+(offset+c*dt)*decay;velocity=(velocity-frequency*c*dt)*decay;
        value=Math.clamp(value,0,1);
    }
    void clear(){value=velocity=0;}
}
