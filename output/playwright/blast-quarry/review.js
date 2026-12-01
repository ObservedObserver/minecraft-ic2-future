async (page) => {
 const errors=[];page.on('pageerror',e=>errors.push(e.message));
 await page.waitForFunction(()=>window.QUARRY_READY===true);
 const results=[];
 const labels=['爆破矿机','主轨段','移动横梁段','横梁驱动座','矿机滑座','供料控制端','轨道端挡','独立安装架','吸水插盒 · 复用','冷凝插盒 · 复用'];
 for(let i=0;i<labels.length;i++){
  await page.getByRole('button',{name:String(i+1).padStart(2,'0')+' '+labels[i]+' ↗',exact:true}).click();
  const state=await page.evaluate(()=>window.QUARRY_REVIEW_STATE);if(state.mode!=='parts'||!state.cuboids)throw Error('Part did not render');
  const link=page.getByRole('link',{name:/Blockbench/});const href=await link.getAttribute('href');const res=await page.request.get(new URL(href,page.url()).href);if(res.status()!==200)throw Error('Broken download '+href);
  const bb=await res.json();if(bb.elements.length!==state.cuboids)throw Error('Export mismatch');
  await page.screenshot({path:'output/playwright/blast-quarry/part-'+state.part+'.png'});results.push({part:state.part,cubes:state.cuboids,download:res.status()});
 }
 await page.getByRole('button',{name:'独立矿机 固定部署 · 下方 3 × 3'}).click();
 await page.screenshot({path:'output/playwright/blast-quarry/solo-final.png'});
 await page.getByRole('checkbox',{name:'安装吸水 / 冷凝插盒'}).check();
 await page.getByRole('combobox',{name:'查看角度'}).selectOption('under');
 await page.screenshot({path:'output/playwright/blast-quarry/solo-under.png'});
 await page.getByRole('combobox',{name:'查看角度'}).selectOption('iso');
 await page.screenshot({path:'output/playwright/blast-quarry/solo-modules-final.png'});
 await page.getByRole('button',{name:'轨道作业站 单侧主轨 + 移动悬臂梁'}).click();
 for(const label of ['主轨行程','横梁跨度','横梁位置','矿机位置']){const s=page.getByRole('slider',{name:label,exact:true});await s.focus();await s.press('End');}
 await page.screenshot({path:'output/playwright/blast-quarry/rail-max-end.png'});
 const edge=await page.evaluate(()=>window.QUARRY_REVIEW_STATE);
 if(edge.width!==18||edge.depth!==18||edge.x!==8.5||edge.z!==8.5)throw Error('Endpoint mismatch');
 await page.getByRole('button',{name:'播放移动示意'}).click();
 const a=await page.evaluate(()=>window.QUARRY_REVIEW_STATE.x);await page.waitForTimeout(650);const b=await page.evaluate(()=>window.QUARRY_REVIEW_STATE.x);if(a===b)throw Error('Animation did not move');
 await page.getByRole('button',{name:'暂停移动示意'}).click();
 await page.reload();await page.waitForFunction(()=>window.QUARRY_READY);await page.screenshot({path:'output/playwright/blast-quarry/rail-final.png'});
 await page.setViewportSize({width:900,height:900});await page.screenshot({path:'output/playwright/blast-quarry/narrow-final.png'});
 const overflow=await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth);if(overflow)throw Error('Page overflows viewport');
 await page.setViewportSize({width:1512,height:982});
 console.log(JSON.stringify({parts:results,edge,animationMoves:true,narrowOverflow:overflow,pageErrors:errors}));if(errors.length)throw Error(errors.join('\n'));
}
