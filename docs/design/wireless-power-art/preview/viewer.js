/* Direct renderer for the delivered cuboid JSON and PNGs. No concept-art assets. */
'use strict';
const A=window.WIRELESS_ASSETS, canvas=document.querySelector('#view');
const gl=canvas.getContext('webgl',{antialias:true,preserveDrawingBuffer:true});
if(!gl){document.querySelector('#error').textContent='此浏览器未启用 WebGL，无法显示三维模型。';document.querySelector('#error').style.display='block';throw Error('WebGL unavailable');}
function shader(type,source){const s=gl.createShader(type);gl.shaderSource(s,source);gl.compileShader(s);if(!gl.getShaderParameter(s,gl.COMPILE_STATUS))throw Error(gl.getShaderInfoLog(s));return s;}
const program=gl.createProgram();
gl.attachShader(program,shader(gl.VERTEX_SHADER,`attribute vec3 position;attribute vec2 uv;attribute float shade;uniform mat4 matrix;varying vec2 vUV;varying float vShade;void main(){gl_Position=matrix*vec4(position,1.0);vUV=uv;vShade=shade;}`));
gl.attachShader(program,shader(gl.FRAGMENT_SHADER,`precision mediump float;uniform sampler2D tex;uniform float frame;uniform float frames;varying vec2 vUV;varying float vShade;void main(){vec2 p=vec2(clamp(vUV.x,0.0001,0.9999),(clamp(vUV.y,0.0001,0.9999)+frame)/frames);vec4 c=texture2D(tex,p);if(c.a<0.005)discard;gl_FragColor=vec4(c.rgb*vShade,c.a);}`));
gl.linkProgram(program);if(!gl.getProgramParameter(program,gl.LINK_STATUS))throw Error(gl.getProgramInfoLog(program));gl.useProgram(program);
const loc={};for(const n of ['position','uv','shade'])loc[n]=gl.getAttribLocation(program,n);for(const n of ['matrix','frame','frames'])loc[n]=gl.getUniformLocation(program,n);
gl.enable(gl.DEPTH_TEST);gl.enable(gl.BLEND);gl.blendFunc(gl.SRC_ALPHA,gl.ONE_MINUS_SRC_ALPHA);
const textureMap={}, meshCache={};
function loadTexture(ref,info){return new Promise((resolve,reject)=>{const image=new Image();image.onload=()=>{const tex=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,tex);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,image);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.NEAREST);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.NEAREST);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE);textureMap[ref]={tex,frames:image.height/image.width,ticks:info.animation?.frametime||1};resolve();};image.onerror=reject;image.src=info.url;});}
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
function mesh(name){if(meshCache[name])return meshCache[name];const model=A.models[name],groups={};for(const element of model.elements){for(const [face,def]of Object.entries(element.faces)){const ref=model.textures[def.texture.slice(1)],list=groups[ref]||=[];let p=vertices(element,face).map(v=>rotateElement(v,element.rotation));const [u0,v0,u1,v1]=def.uv.map(v=>v/16),uv=[[u0,v0],[u0,v1],[u1,v1],[u1,v0]],light={up:1,down:.45,north:1,south:.8,west:.76,east:.93}[face];for(const i of [0,1,2,0,2,3])list.push(...p[i],...uv[i],light);}}
return meshCache[name]=Object.entries(groups).map(([ref,data])=>{const buffer=gl.createBuffer();gl.bindBuffer(gl.ARRAY_BUFFER,buffer);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(data),gl.STATIC_DRAW);return {ref,buffer,count:data.length/6};});}
function drawMesh(name,world,vp,time){gl.uniformMatrix4fv(loc.matrix,false,multiply(vp,world));for(const g of mesh(name)){const t=textureMap[g.ref];gl.bindTexture(gl.TEXTURE_2D,t.tex);gl.uniform1f(loc.frames,t.frames);gl.uniform1f(loc.frame,Math.floor(time*20/t.ticks)%t.frames);gl.bindBuffer(gl.ARRAY_BUFFER,g.buffer);for(const [n,size,offset]of [['position',3,0],['uv',2,12],['shade',1,20]]){gl.enableVertexAttribArray(loc[n]);gl.vertexAttribPointer(loc[n],size,gl.FLOAT,false,24,offset);}gl.drawArrays(gl.TRIANGLES,0,g.count);}}
let yaw=-2.60,pitch=.30,distance=3,playing=true,time=0,last=performance.now(),drag=null,scene='overview';
const select=id=>document.querySelector('#'+id).value;
function setCamera(){
 scene=select('scene');const tier=select('tier'),index=A.tiers.findIndex(t=>t.id===tier);
 yaw=-2.56;pitch=.17;distance=scene==='coil'?.68:scene==='overview'?3:scene==='exploded'?3.6:scene==='detail'?1.65:2.3;
 document.querySelector('#legend').textContent={coil:'绕组近景 · 实际模型',overview:'四款共用定稿结构 · 拖动旋转',detail:'拖动检查前后与端口 · 模型限制在一格内',exploded:'通用机座 + 可拆换内核',core:'独立内核物品 · 与装配模型使用相同几何'}[scene];
 const layout=document.querySelector('.comparison'),ref=document.querySelector('.reference'),img=ref.querySelector('img');
 layout.classList.toggle('coil-closeup',scene==='coil');
 layout.classList.toggle('family-overview',scene==='overview');
 ref.classList.toggle('variant-reference',tier!=='copper');
 img.src=tier==='copper'?(scene==='coil'?'../reference/copper-winding-detail.png':'../reference/copper-detail.png'):'../v1/concept-board.png';
 img.style.transform=tier==='copper'?'':`translate(${-25*index}%,-10.5%)`;
 img.alt=A.tiers[index].zh+'概念参考';ref.querySelector('figcaption').textContent='概念图 · '+A.tiers[index].zh;
}
canvas.addEventListener('pointerdown',e=>{drag=[e.clientX,e.clientY];canvas.setPointerCapture(e.pointerId);});
canvas.addEventListener('pointerup',()=>drag=null);canvas.addEventListener('pointercancel',()=>drag=null);
canvas.addEventListener('pointermove',e=>{if(drag){yaw-=(e.clientX-drag[0])*.008;pitch=Math.max(-.25,Math.min(1.48,pitch+(e.clientY-drag[1])*.008));drag=[e.clientX,e.clientY];}});
canvas.addEventListener('wheel',e=>{e.preventDefault();distance=Math.max(scene==='coil'?.5:1.25,Math.min(16,distance*Math.exp(e.deltaY*.001)));},{passive:false});
document.querySelector('#reset').onclick=setCamera;document.querySelector('#scene').onchange=setCamera;document.querySelector('#tier').onchange=setCamera;
document.querySelector('#play').onclick=()=>{playing=!playing;document.querySelector('#play').textContent=playing?'暂停灯光':'播放灯光';document.querySelector('#play').setAttribute('aria-pressed',String(!playing));};
const gridBuffer=gl.createBuffer(),gridData=[];
for(let i=-6;i<=6;i++)for(const p of [[i,-.015,-6],[i,-.015,6],[-6,-.015,i],[6,-.015,i]])gridData.push(...p,0,0,1);
gl.bindBuffer(gl.ARRAY_BUFFER,gridBuffer);gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(gridData),gl.STATIC_DRAW);
const white=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,white);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,1,1,0,gl.RGBA,gl.UNSIGNED_BYTE,new Uint8Array([191,192,183,255]));gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.NEAREST);
function drawGrid(vp){gl.uniformMatrix4fv(loc.matrix,false,vp);gl.bindTexture(gl.TEXTURE_2D,white);gl.uniform1f(loc.frame,0);gl.uniform1f(loc.frames,1);gl.bindBuffer(gl.ARRAY_BUFFER,gridBuffer);for(const [n,size,offset]of [['position',3,0],['uv',2,12],['shade',1,20]]){gl.enableVertexAttribArray(loc[n]);gl.vertexAttribPointer(loc[n],size,gl.FLOAT,false,24,offset);}gl.drawArrays(gl.LINES,0,gridData.length/6);}
// Contact shadow belongs to the review environment, not the shipped machine model.
const shadowBuffer=gl.createBuffer();
gl.bindBuffer(gl.ARRAY_BUFFER,shadowBuffer);
gl.bufferData(gl.ARRAY_BUFFER,new Float32Array([-.3,-.008,-.3,0,0,1, -.3,-.008,1.3,0,1,1, 1.3,-.008,1.3,1,1,1, -.3,-.008,-.3,0,0,1, 1.3,-.008,1.3,1,1,1, 1.3,-.008,-.3,1,0,1]),gl.STATIC_DRAW);
const shadowTexture=gl.createTexture(),shadowPixels=new Uint8Array(64*64*4);
for(let y=0;y<64;y++)for(let x=0;x<64;x++){const i=(y*64+x)*4,r=Math.pow((x-31.5)/25,4)+Math.pow((y-31.5)/25,4);shadowPixels.set([58,61,53,Math.round(70*Math.exp(-r*2.4))],i);}
gl.bindTexture(gl.TEXTURE_2D,shadowTexture);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,64,64,0,gl.RGBA,gl.UNSIGNED_BYTE,shadowPixels);
gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.LINEAR);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.LINEAR);
gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE);
function drawShadow(vp){gl.uniformMatrix4fv(loc.matrix,false,vp);gl.bindTexture(gl.TEXTURE_2D,shadowTexture);gl.uniform1f(loc.frame,0);gl.uniform1f(loc.frames,1);gl.bindBuffer(gl.ARRAY_BUFFER,shadowBuffer);for(const [n,size,offset]of [['position',3,0],['uv',2,12],['shade',1,20]]){gl.enableVertexAttribArray(loc[n]);gl.vertexAttribPointer(loc[n],size,gl.FLOAT,false,24,offset);}gl.drawArrays(gl.TRIANGLES,0,6);}
function render(now){
 const dt=Math.min(.1,(now-last)/1000);last=now;if(playing)time+=dt;
 const ratio=Math.min(devicePixelRatio,2),w=Math.round(canvas.clientWidth*ratio),h=Math.round(canvas.clientHeight*ratio);
 if(canvas.width!==w||canvas.height!==h){canvas.width=w;canvas.height=h;}
 gl.viewport(0,0,w,h);gl.clearColor(.91,.915,.89,1);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
 const suffix=select('mode')+'_'+select('state'),tier=select('tier');
 function view(x,y,width,height,target,d){
  gl.viewport(x,y,width,height);
  const eye=[target[0]+Math.sin(yaw)*Math.cos(pitch)*d,target[1]+Math.sin(pitch)*d,target[2]+Math.cos(yaw)*Math.cos(pitch)*d];
  return multiply(orthographic(width/height,d),camera(eye,target));
 }
 if(scene==='overview'){
  const cols=canvas.clientWidth<1050?2:4,rows=4/cols;
  A.tiers.forEach((t,i)=>{
   const width=Math.floor(w/cols),cellHeight=Math.floor(h/rows),height=cellHeight-40*ratio,x=(i%cols)*width,y=(rows-1-Math.floor(i/cols))*cellHeight+40*ratio;
   const fitted=1.4/(2*Math.tan(Math.PI/8)*Math.min(width/height,1))*distance/3;
   const vp=view(x,y,width,height,[.5,.5,.5],fitted);
   drawShadow(vp);if(document.querySelector('#grid').checked)drawGrid(vp);
   drawMesh(t.id+'/'+suffix,transform(0,0,0),vp,time);
  });
 }else{
  const target=scene==='exploded'?[.5,.95,.5]:scene==='coil'?[.5,.64,.5]:[.5,.5,.5],vp=view(0,0,w,h,target,distance);
  if(scene!=='core')drawShadow(vp);if(document.querySelector('#grid').checked)drawGrid(vp);
  const draw=(name,y=0)=>drawMesh(name,transform(0,y,0),vp,time);
  if(scene==='detail'||scene==='coil')draw(tier+'/'+suffix);
  else if(scene==='core')draw(tier+'/core',-.25);
  else{draw('empty');draw(tier+'/core',Number(document.querySelector('#lift').value));}
 }
 window.WIRELESS_REVIEW_STATE={scene,tier,mode:select('mode'),state:select('state'),playing,time,models:Object.keys(A.models).length,textures:Object.keys(textureMap).length};
 requestAnimationFrame(render);
}
Promise.all(Object.entries(A.textures).map(([ref,info])=>loadTexture(ref,info))).then(()=>{setCamera();requestAnimationFrame(render);window.WIRELESS_READY=true;}).catch(error=>{document.querySelector('#error').textContent=String(error);document.querySelector('#error').style.display='block';});
for(const t of A.tiers)for(const name of ['band_1','band_2','band_3','band_top']){
 const ref=`ic2:block/wireless_power/${t.id}/${name}`,card=document.createElement('div');card.className='tex';
 const sprite=document.createElement('div');sprite.className='sprite';sprite.style.backgroundImage=`url('${A.textures[ref].url}')`;
 const label=document.createElement('code');label.textContent=t.zh+' / '+name+'.png';card.append(sprite,label);document.querySelector('#textures').append(card);
}
