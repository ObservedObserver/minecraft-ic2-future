/* Renders geometry.json's exported cuboids and their exact texture UVs. */
'use strict';
const A=window.QUARRY_ASSETS,canvas=document.querySelector('#view'),gl=canvas.getContext('webgl',{antialias:true,preserveDrawingBuffer:true});
if(!gl)throw Error('WebGL unavailable');
function shader(type,source){const s=gl.createShader(type);gl.shaderSource(s,source);gl.compileShader(s);if(!gl.getShaderParameter(s,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(s));return s;}
const program=gl.createProgram();
gl.attachShader(program,shader(gl.VERTEX_SHADER,'attribute vec3 position;attribute vec2 uv;attribute float shade;uniform mat4 matrix;varying vec2 vUV;varying float vShade;void main(){gl_Position=matrix*vec4(position,1.0);vUV=uv;vShade=shade;}'));
gl.attachShader(program,shader(gl.FRAGMENT_SHADER,'precision mediump float;uniform sampler2D tex;varying vec2 vUV;varying float vShade;void main(){vec4 c=texture2D(tex,vUV);if(c.a<0.01)discard;gl_FragColor=vec4(c.rgb*vShade,c.a);}'));
gl.linkProgram(program);if(!gl.getProgramParameter(program,gl.LINK_STATUS))throw Error(gl.getProgramInfoLog(program));gl.useProgram(program);
const loc={matrix:gl.getUniformLocation(program,'matrix')};for(const n of ['position','uv','shade'])loc[n]=gl.getAttribLocation(program,n);
gl.enable(gl.DEPTH_TEST);gl.enable(gl.BLEND);gl.blendFunc(gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA);
function multiply(a,b){const o=new Float32Array(16);for(let c=0;c<4;c++)for(let r=0;r<4;r++)for(let k=0;k<4;k++)o[c*4+r]+=a[k*4+r]*b[c*4+k];return o;}
function normalize(a){const l=Math.hypot(...a);return a.map(x=>x/l);}
function cross(a,b){return [a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];}
function dot(a,b){return a.reduce((s,x,i)=>s+x*b[i],0);}
function camera(eye,target){const z=normalize(eye.map((x,i)=>x-target[i])),x=normalize(cross([0,1,0],z)),y=cross(z,x);return new Float32Array([x[0],y[0],z[0],0,x[1],y[1],z[1],0,x[2],y[2],z[2],0,-dot(x,eye),-dot(y,eye),-dot(z,eye),1]);}
function orthographic(aspect,d){const h=d*Math.tan(Math.PI/8),w=h*aspect,n=.1,f=100;return new Float32Array([1/w,0,0,0,0,1/h,0,0,0,0,-2/(f-n),0,0,0,-(f+n)/(f-n),1]);}
function transform(x,y,z,angle=0,pivot=[.5,0,.5]){const c=Math.cos(angle),s=Math.sin(angle),[px,,pz]=pivot;return new Float32Array([c,0,-s,0,0,1,0,0,s,0,c,0,x+px-c*px-s*pz,y,z+pz+s*px-c*pz,1]);}
function vertices(element,face){const [a,b,c]=element.from.map(v=>v/16),[d,e,f]=element.to.map(v=>v/16);return {up:[[a,e,c],[a,e,f],[d,e,f],[d,e,c]],down:[[a,b,f],[a,b,c],[d,b,c],[d,b,f]],north:[[d,e,c],[d,b,c],[a,b,c],[a,e,c]],south:[[a,e,f],[a,b,f],[d,b,f],[d,e,f]],west:[[a,e,c],[a,b,c],[a,b,f],[a,e,f]],east:[[d,e,f],[d,b,f],[d,b,c],[d,e,c]]}[face];}
function rotateElement(v,r){
 if(!r)return v;
 const origin=r.origin.map(x=>x/16),p=v.map((x,i)=>x-origin[i]),a=r.angle*Math.PI/180,c=Math.cos(a),s=Math.sin(a);
 const axes={x:[1,2],y:[2,0],z:[0,1]},[i,j]=axes[r.axis],u=p[i],w=p[j];
 p[i]=u*c-w*s;p[j]=u*s+w*c;
 return p.map((x,k)=>x+origin[k]);
}
function buffer(data){const b=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,b);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(data),gl.STATIC_DRAW);return {buffer:b,count:data.length/6};}
function draw(b,matrix,tex,mode=gl.TRIANGLES){gl.uniformMatrix4fv(loc.matrix,false,matrix);gl.bindTexture(gl.TEXTURE_2D,tex);gl.bindBuffer(gl.ARRAY_BUFFER,b.buffer);for(const [n,size,offset]of [['position',3,0],['uv',2,12],['shade',1,20]]){gl.enableVertexAttribArray(loc[n]);gl.vertexAttribPointer(loc[n],size,gl.FLOAT,false,24,offset);}gl.drawArrays(mode,0,b.count);}
function solid(rgba){const t=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,t);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,1,1,0,gl.RGBA,gl.UNSIGNED_BYTE,new Uint8Array(rgba));gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.NEAREST);return t;}
const el=id=>document.getElementById(id);
const textures={white:solid([198,207,188,255]),floor:solid([153,165,150,255]),rim:solid([185,195,167,255]),gold:solid([207,131,54,255]),body:solid([95,130,122,255]),skin:solid([186,156,121,255]),pants:solid([64,79,81,255])};
function mesh(cubes){const data=[];for(const e of cubes)for(const [face,def]of Object.entries(e.faces)){const p=vertices(e,face),[u0,v0,u1,v1]=def.uv.map((v,i)=>v/A.texture_size[i%2]),uv=[[u0,v0],[u0,v1],[u1,v1],[u1,v0]],light={up:1,down:.49,north:.8,south:.93,west:.7,east:.85}[face];for(const i of [0,1,2,0,2,3])data.push(...p[i],...uv[i],light);}return buffer(data);}
const meshes=Object.fromEntries(Object.keys(A.parts).map(g=>[g,mesh(A.cubes.filter(c=>c.group===g))]));
const unit=mesh([{from:[0,0,0],to:[16,16,16],faces:Object.fromEntries(['up','down','north','south','east','west'].map(f=>[f,{uv:[0,0,1,1]}]))}]);
function scale(x,y,z,sx,sy,sz){return new Float32Array([sx,0,0,0,0,sy,0,0,0,0,sz,0,x,y,z,1]);}
const lines=buffer([0,0,0,0,0,1,1,0,0,0,0,1]);
let texture,mode='rail',part='miner',yaw=-2.35,pitch=.58,distance=24,target=[0,0,0],drag=null,playing=false,elapsed=0,last=0,instances=[],w=9,d=12;
const dims=g=>{const c=A.cubes.filter(x=>x.group===g);return [0,1,2].map(i=>[Math.min(...c.map(x=>x.from[i]))/16,Math.max(...c.map(x=>x.to[i]))/16]);};
function add(g,x=0,y=0,z=0){instances.push({g,x,y,z});}
function machine(x,y,z){add('miner',x,y,z);if(el('modules').checked){add('water',x-.875,y+.2,z);add('cooling',x+.875,y+.2,z);}}
function scene(){instances=[];w=+el('width').value;d=+el('depth').value;let x=(+el('x').value/100-.5)*(w-1),z=(+el('z').value/100-.5)*(d-1);
 if(mode==='parts')add(part);
 else if(mode==='solo'){machine(0,.125,0);add('mount',0,.125,0);}
 else{const railz=-d/2-.5,ry=1.7,by=ry+7/16;for(let i=0;i<w;i++)add('rail',-w/2+i+.5,ry,railz);add('end',w/2,ry,railz);add('controller',-w/2-.6,ry,railz);add('drive',x,ry,railz);for(let i=0;i<d;i++)add('beam',x,by,-d/2+i+.5);add('saddle',x,by,z);machine(x,by-21/16,z);}
 el('count').textContent=instances.reduce((n,a)=>n+A.cubes.filter(c=>c.group===a.g).length,0).toLocaleString();
 el('width-value').textContent=w+' 格';el('depth-value').textContent=d+' 格';el('x-value').textContent=el('x').value+'%';el('z-value').textContent=el('z').value+'%';
 el('measure').textContent=mode==='rail'?`${w} × ${d} 格`:mode==='solo'?'3 × 3 格':dims(part).map(v=>+(v[1]-v[0]).toFixed(3)).join(' × ')+' 格';
 el('status').textContent=mode==='parts'?'16 模型单位 = 1 格':playing?'移动示意 · 非游戏逻辑':'暂停 · 可拖动位置滑块';
 window.QUARRY_REVIEW_STATE={revision:A.revision,mode,part,width:w,depth:d,x,z,playing,modules:el('modules').checked,instances:instances.length,cuboids:+el('count').textContent.replaceAll(',','')};
}
function resetCamera(){if(mode==='rail'){target=[0,.2,-.2];distance=Math.max(w,d)*1.9;}else if(mode==='solo'){target=[0,.1,0];distance=8;}else{const a=dims(part);target=a.map(v=>(v[0]+v[1])/2);distance=Math.max(...a.map(v=>v[1]-v[0]))*2.7;}
 ({iso:()=>{yaw=-2.35;pitch=.58;},front:()=>{yaw=Math.PI;pitch=.13;},rear:()=>{yaw=0;pitch=.13;},side:()=>{yaw=-Math.PI/2;pitch=.13;},top:()=>{yaw=0;pitch=1.56;},under:()=>{yaw=-.7;pitch=-.75;}}[el('angle').value])();}
function updateUI(){document.querySelectorAll('[data-mode]').forEach(b=>b.classList.toggle('active',b.dataset.mode===mode));document.querySelectorAll('[data-part]').forEach(b=>b.classList.toggle('active',mode==='parts'&&b.dataset.part===part));
 el('dimensions').classList.toggle('off',mode!=='rail');el('movement').classList.toggle('off',mode!=='rail');
 el('title').textContent=mode==='rail'?'轨道作业站':mode==='solo'?'独立爆破矿机':A.parts[part].name;
 el('subtitle').textContent=mode==='rail'?'单侧固定主轨 · X 横梁移动 · Z 矿机移动':mode==='solo'?'同一核心 · 短托臂跨井 · 固定 3 × 3 开挖':'零件原始比例 · 可从底部检查连接结构';
 el('scene-tag').textContent=mode==='rail'?'ASSEMBLY / 01':mode==='solo'?'STANDALONE / 02':'COMPONENT / '+String(Object.keys(A.parts).indexOf(part)+1).padStart(2,'0');
 el('detail-title').textContent=mode==='parts'?'部件说明':'作业范围';el('stat-label').textContent=mode==='parts'?'宽 × 高 × 深':'范围';
 el('description').textContent=mode==='parts'?A.parts[part].description:mode==='rail'?'一条主轨承载悬臂横梁，矿机在横梁上往返。无需四角支柱。':'不装轨道也能独立部署。底部方形爆破口朝下，安装架的支点留在 3×3 井口外。';
 el('bb-download').href='../../../../mods/infrastructure/art/blast-quarry/'+(mode==='parts'?part:'miner')+'.bbmodel';
 el('bb-download').textContent='↓ '+A.parts[mode==='parts'?part:'miner'].name+' · Blockbench';scene();resetCamera();}
for(const [i,[g,info]]of Object.entries(A.parts).entries()){const b=document.createElement('button');b.className='part';b.dataset.part=g;b.innerHTML=`<span class="num">${String(i+1).padStart(2,'0')}</span><span>${info.name}</span><span class="dot">↗</span>`;b.onclick=()=>{mode='parts';part=g;stop();updateUI();};el('part-list').append(b);}
function stop(){playing=false;el('play').textContent='播放移动示意';}
document.querySelectorAll('[data-mode]').forEach(b=>b.onclick=()=>{mode=b.dataset.mode;stop();updateUI();});
el('play').onclick=()=>{playing=!playing;elapsed=0;el('play').textContent=playing?'暂停移动示意':'播放移动示意';};
for(const id of ['width','depth'])el(id).oninput=()=>{stop();scene();resetCamera();};
for(const id of ['x','z'])el(id).oninput=()=>{stop();scene();};
for(const id of ['modules','grid','human'])el(id).onchange=scene;
el('angle').onchange=resetCamera;el('reset').onclick=resetCamera;
canvas.addEventListener('pointerdown',e=>{drag=[e.clientX,e.clientY];canvas.setPointerCapture(e.pointerId);});for(const ev of ['pointerup','pointercancel','lostpointercapture'])canvas.addEventListener(ev,()=>drag=null);
canvas.addEventListener('pointermove',e=>{if(drag&&e.buttons===1){yaw-=(e.clientX-drag[0])*.008;pitch=Math.max(-1.4,Math.min(1.56,pitch+(e.clientY-drag[1])*.008));drag=[e.clientX,e.clientY];}});
canvas.addEventListener('wheel',e=>{e.preventDefault();distance=Math.max(1.3,Math.min(85,distance*Math.exp(e.deltaY*.001)));},{passive:false});
function box(vp,x,y,z,sx,sy,sz,tex){draw(unit,multiply(vp,scale(x,y,z,sx,sy,sz)),tex);}
function line(vp,x,y,z,sx,sz,tex){const mat=new Float32Array([sx,0,sz,0,0,1,0,0,0,0,1,0,x,y,z,1]);draw(lines,multiply(vp,mat),tex,gl.LINES);}
function environment(vp){let W=mode==='rail'?w:3,D=mode==='rail'?d:3;if(mode==='parts'){if(el('grid').checked)for(let i=-3;i<=3;i++){line(vp,i,-.1,-3,0,6,textures.white);line(vp,-3,-.1,i,6,0,textures.white);}return;}
 box(vp,-W/2,-2,-D/2,W,.08,D,textures.floor);
 for(const [x,z,ww,dd]of [[-W/2-1,-D/2-1,W+2,1],[-W/2-1,D/2,W+2,1],[-W/2-1,-D/2,1,D],[W/2,-D/2,1,D]])box(vp,x,-.2,z,ww,.2,dd,textures.rim);
 if(el('grid').checked){for(let i=0;i<=W;i++)line(vp,-W/2+i,-1.91,-D/2,0,D,textures.white);for(let i=0;i<=D;i++)line(vp,-W/2,-1.91,-D/2+i,W,0,textures.white);
 const a=window.QUARRY_REVIEW_STATE,x=mode==='rail'?a.x:0,z=mode==='rail'?a.z:0,l=Math.max(-W/2,x-1.5),r=Math.min(W/2,x+1.5),n=Math.max(-D/2,z-1.5),s=Math.min(D/2,z+1.5);for(const [xx,zz,dx,dz]of [[l,n,r-l,0],[l,s,r-l,0],[l,n,0,s-n],[r,n,0,s-n]])line(vp,xx,-1.89,zz,dx,dz,textures.gold);}
 if(el('human').checked){let x=-W/2-.7,z=D/2+.3;box(vp,x-.16,0,z-.13,.13,.72,.26,textures.pants);box(vp,x+.03,0,z-.13,.13,.72,.26,textures.pants);box(vp,x-.24,.72,z-.14,.48,.62,.28,textures.body);box(vp,x-.21,1.34,z-.21,.42,.46,.42,textures.skin);for(const s of [-1,1])box(vp,x+s*.30-.07,.72,z-.12,.14,.58,.24,textures.body);}}
function render(t){const dt=Math.min((t-(last||t))/1000,.1);last=t;if(playing&&mode==='rail'){elapsed+=dt;const path=[];for(let row=0;row<5;row++){path.push([row%2?100:0,row*25],[row%2?0:100,row*25]);}path.push(...path.slice(0,-1).reverse());const segments=path.slice(1).map((p,i)=>({a:path[i],b:p,d:p[0]===path[i][0]?1.2:5}));const total=segments.reduce((n,s)=>n+s.d,0);let phase=elapsed%total;let seg=segments[0];for(const s of segments){seg=s;if(phase<s.d)break;phase-=s.d;}const f=phase/seg.d,u=f*f*(3-2*f);el('x').value=Math.round(seg.a[0]+(seg.b[0]-seg.a[0])*u);el('z').value=Math.round(seg.a[1]+(seg.b[1]-seg.a[1])*u);scene();}
 const ratio=Math.min(devicePixelRatio,2),ww=Math.round(canvas.clientWidth*ratio),hh=Math.round(canvas.clientHeight*ratio);if(canvas.width!==ww||canvas.height!==hh){canvas.width=ww;canvas.height=hh;}gl.viewport(0,0,ww,hh);gl.clearColor(.91,.925,.89,1);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
 const aspect=ww/hh,dist=distance/Math.min(aspect,1),eye=[target[0]+Math.sin(yaw)*Math.cos(pitch)*dist,target[1]+Math.sin(pitch)*dist,target[2]+Math.cos(yaw)*Math.cos(pitch)*dist],vp=multiply(orthographic(aspect,dist),camera(eye,target));environment(vp);for(const a of instances)draw(meshes[a.g],multiply(vp,transform(a.x,a.y,a.z)),texture);requestAnimationFrame(render);}
const img=new Image();img.onload=()=>{texture=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,texture);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,img);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.NEAREST);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.NEAREST);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE);updateUI();window.QUARRY_READY=true;requestAnimationFrame(render);};img.onerror=()=>el('error').textContent='贴图未能加载，请刷新页面。';img.src=A.texture;el('atlas').src=A.texture;
