/* Renders geometry.json's exported cuboids and their exact texture UVs. */
'use strict';
const A=window.TBM_ASSETS,canvas=document.querySelector('#view'),gl=canvas.getContext('webgl',{antialias:true,preserveDrawingBuffer:true});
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
const white=solid([175,181,165,255]),gold=solid([182,136,30,255]),shadow=solid([70,71,62,40]);
const meshes={};for(const g of A.groups){const data=[];for(const e of A.cubes.filter(c=>c.group===g)){for(const [face,def]of Object.entries(e.faces)){const p=vertices(e,face),[u0,v0,u1,v1]=def.uv.map(v=>v/512),uv=[[u0,v0],[u0,v1],[u1,v1],[u1,v0]],light={up:1,down:.48,north:.84,south:.8,west:.72,east:.93}[face];for(const i of [0,1,2,0,2,3])data.push(...p[i],...uv[i],light);}}meshes[g]=buffer(data);}
const gridData=[];for(let i=-4;i<=4;i++)for(const p of [[i,-.015,-4],[i,-.015,4],[-4,-.015,i],[4,-.015,i]])gridData.push(...p,0,0,1);const grid=buffer(gridData);
const boundary=[];for(const [a,b] of [[[-1.5,0,-1.75],[1.5,0,-1.75]],[[1.5,0,-1.75],[1.5,0,1.25]],[[1.5,0,1.25],[-1.5,0,1.25]],[[-1.5,0,1.25],[-1.5,0,-1.75]]])for(const p of [a,b])boundary.push(p[0],.01,p[2],0,0,1);const bounds=buffer(boundary);
const shadowData=[];for(const p of [[-1.4,-.008,-1.6],[-1.4,-.008,1.3],[1.4,-.008,1.3],[-1.4,-.008,-1.6],[1.4,-.008,1.3],[1.4,-.008,-1.6]])shadowData.push(...p,0,0,1);const shadowBuffer=buffer(shadowData);
let yaw=2.4,pitch=.47,distance=6,target=[0,1.25,-.1],drag=null,texture;
const el=id=>document.getElementById(id),selected=id=>el(id).value;
const names={all:'整机',water:'吸水盒',battery:'电池盒',cooling:'冷凝盒',lining:'施工盒',cargo:'扩展货仓',generator:'燃料发电盒'};
function reset(){drag=null;const focus=selected('focus');distance=focus==='all'?6:2.2;const e=A.cubes.filter(c=>c.group===focus);target=focus==='all'?[0,1.25,-.1]:[0,1,2].map(i=>(Math.min(...e.map(x=>x.from[i]))+Math.max(...e.map(x=>x.to[i])))/32);({front:()=>{yaw=2.35;pitch=.5;},rear:()=>{yaw=.8;pitch=.43;},other:()=>{yaw=-.85;pitch=.42;},side:()=>{yaw=Math.PI/2;pitch=.1;},top:()=>{yaw=Math.PI;pitch=1.56;}}[selected('viewpoint')])();el('legend').textContent=names[focus]+' · '+(focus==='all'?'车身 2.75 × 2.5 格':'装车使用同一份部件');}
for(const n of ['viewpoint','focus'])el(n).onchange=reset;el('reset').onclick=reset;
canvas.addEventListener('pointerdown',e=>{drag=[e.clientX,e.clientY];canvas.setPointerCapture(e.pointerId);});canvas.addEventListener('pointerup',()=>drag=null);canvas.addEventListener('pointercancel',()=>drag=null);canvas.addEventListener('lostpointercapture',()=>drag=null);
canvas.addEventListener('pointermove',e=>{if(drag && e.buttons===1){yaw-=(e.clientX-drag[0])*.008;pitch=Math.max(-.15,Math.min(1.56,pitch+(e.clientY-drag[1])*.008));drag=[e.clientX,e.clientY];}});
canvas.addEventListener('wheel',e=>{e.preventDefault();distance=Math.max(.9,Math.min(15,distance*Math.exp(e.deltaY*.001)));},{passive:false});
function render(){const ratio=Math.min(devicePixelRatio,2),w=Math.round(canvas.clientWidth*ratio),h=Math.round(canvas.clientHeight*ratio);if(canvas.width!==w||canvas.height!==h){canvas.width=w;canvas.height=h;}gl.viewport(0,0,w,h);gl.clearColor(.926,.925,.897,1);gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);const aspect=w/h,d=distance/Math.min(aspect,1),eye=[target[0]+Math.sin(yaw)*Math.cos(pitch)*d,target[1]+Math.sin(pitch)*d,target[2]+Math.cos(yaw)*Math.cos(pitch)*d],vp=multiply(orthographic(aspect,d),camera(eye,target));const focus=selected('focus');if(focus==='all'){draw(shadowBuffer,vp,shadow);if(el('grid').checked)draw(grid,vp,white,gl.LINES);if(el('bounds').checked)draw(bounds,vp,gold,gl.LINES);}const active=focus==='all'?['body',...(el('head').checked?['head']:[]),'water','battery','cooling','lining',selected('rear-slot'),...(el('pilot').checked?['pilot']:[])]:[focus];for(const g of active)draw(meshes[g],vp,texture);window.TBM_REVIEW_STATE={revision:A.revision,focus,rear:selected('rear-slot'),active,view:selected('viewpoint'),yaw,pitch,distance,cuboids:active.reduce((n,g)=>n+A.cubes.filter(e=>e.group===g).length,0)};requestAnimationFrame(render);}
const image=new Image();image.onload=()=>{texture=gl.createTexture();gl.bindTexture(gl.TEXTURE_2D,texture);gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,gl.RGBA,gl.UNSIGNED_BYTE,image);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MIN_FILTER,gl.NEAREST);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_MAG_FILTER,gl.NEAREST);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_S,gl.CLAMP_TO_EDGE);gl.texParameteri(gl.TEXTURE_2D,gl.TEXTURE_WRAP_T,gl.CLAMP_TO_EDGE);reset();render();window.TBM_READY=true;};image.onerror=()=>el('error').textContent='贴图加载失败';image.src=A.texture;el('atlas').src=A.texture;
