// Run exclusively against the QA build in the dedicated synthetic emulator.
import assert from 'node:assert/strict';
import {execFileSync} from 'node:child_process';
const adb=(...args)=>execFileSync('adb',args,{encoding:'utf8'}).trim();
assert.equal(process.env.ANDROID_SERIAL,'emulator-5582');
assert.equal(adb('emu','avd','name').split(/\r?\n/)[0],'Madu');
const pid=adb('shell','pidof','br.app.madu.ciclo');
assert.match(pid,/^\d+$/)
assert(adb('forward','--list').includes('emulator-5582 tcp:9228 localabstract:webview_devtools_remote_'+pid));
const [target]=await (await fetch('http://127.0.0.1:9228/json/list')).json()
assert.match(target.title,/Cadê Meu Anel\?/)
const socket=new WebSocket(target.webSocketDebuggerUrl)
await new Promise(resolve=>socket.onopen=resolve)
let id=0
function evaluate(expression){
 return new Promise((resolve,reject)=>{
  socket.onmessage=e=>{
   const msg=JSON.parse(e.data)
   if(msg.id!==id)return
   if(msg.error||msg.result.exceptionDetails)return reject(new Error(msg.result?.exceptionDetails?.exception?.description||msg.error?.message))
   resolve(msg.result.result.value)
  }
  socket.send(JSON.stringify({id:++id,method:'Runtime.evaluate',params:{expression,returnByValue:true}}))
 })
}
const run=async (code,expected)=>{
 const body=await evaluate(`(()=>{
 const tap=a=>document.querySelector((modal.open?'dialog ':a.startsWith('tab')?'nav ':'main ')+'[data-do="'+a+'"]').click()
 const submit=fields=>{
   const f=document.querySelector(modal.open?'dialog form':'main form')
   for(const [name,value] of Object.entries(fields)){
    const el=f.elements[name]
    if(el.type==='checkbox')el.checked=value
    else el.value=value
    el.dispatchEvent(new Event('change',{bubbles:true}))
    el.dispatchEvent(new Event('input',{bubbles:true}))
   }
   f.requestSubmit()
   if(modal.open&&modal.querySelector('[role=alert]').textContent)throw Error(modal.querySelector('[role=alert]').textContent)
 }
 ${code}
 return (modal.open?modal:main).innerText
 })()`)
 for(const item of expected)assert(body.includes(item),item+' missing from '+body)
 console.log('OK',expected.join(' / '))
}
try {
 assert(await evaluate('native && !!Device.load()'))
 const mode=process.argv[2]
 if(mode==='tour'){
  const step=async(code,expected,ms)=>{await run(code,expected);await new Promise(done=>setTimeout(done,ms))}
  assert(await evaluate('moves()'))
  await evaluate(`window.framesSeen=[];window.prevFrame=0;window.sampling=true;requestAnimationFrame(function frame(t){
   if(document.getAnimations().length && prevFrame)framesSeen.push(t-prevFrame);window.prevFrame=t
   if(window.sampling)requestAnimationFrame(frame)
  })`)
  await step("reset(6)",['Feito com amor'],1400)
  await step("submit({date:iso(today-8),time:'09:00'})",['Confira as datas'],1100)
  await step("submit({})",['Retirada prevista'],1650)
  await step("document.querySelector('.dial').click()",['Retirada prevista'],1440)
  await step("tap('tab1')",['Calendário'],820)
  await step("tap('next')",['Calendário'],680)
  await step("tap('prev')",['Calendário'],800)
  await step("tap('day'+(today+1))",['Calendário'],700)
  await step("tap('tab2')",['Ajustes'],850)
  await step("tap('tips')",['Uma pausa de 5 dias?'],1650)
  await step("tap('close');tap('tab0')",['Retirada prevista'],1080)
  await step("tap('record')",['Data real'],950)
  await step("submit({pause:5})",['Inserção prevista'],1900)
  assert.equal(await evaluate('JSON.parse(Device.load()).widget.span'),5)
  const stats=await evaluate(`(()=>{window.sampling=false;const deltas=framesSeen.sort((a,b)=>a-b);return [deltas.length,deltas[Math.floor(.5*deltas.length)],deltas[Math.floor(.95*deltas.length)]]})()`)
  console.log('Animated rAF samples, median and p95 ms',stats)
  assert(stats[0]>15)
 }else if(mode==='welcome'){
  await run('reset(6)', ['Cadê Meu Anel?', 'Feito com amor pra você.'])
 }else if(mode==='active'){
  await run("reset(6);submit({date:iso(today-8),time:'09:00'});submit({})",['8 de 21 dias','Retirada prevista'])
 }else if(mode==='due'){
  await run("reset(6);submit({date:iso(today-21),time:new Date(Date.now()+115000).toTimeString().slice(0,5)});submit({})",['Hoje','Retirada prevista'])
  console.log(await evaluate('JSON.parse(Device.load()).alarms.map(a=>[a.local,a.offset])'))
 }else if(mode==='sample'){
  await run("reset(6);submit({date:iso(today-8),time:'09:00'});submit({})",['8 de 21 dias','Retirada prevista'])
  await run("tap('incident');submit({duration:'Mais de 3 horas'})",['Saída percebida na 2ª semana','Registrar retorno'])
  await run("tap('incident');submit({duration:'Mais de 3 horas'})",['Retorno do mesmo anel'])
  await run("tap('replace');submit({})",['0 de 21 dias'])
  await run("tap('undo');tap('tab1')",['Calendário','Retorno do mesmo anel'])
  await run("tap('history');tap('close');tap('tab2')",['Ajustes','Estoque'])
  await run("tap('tab0');reset(6);submit({date:iso(today-8),time:'09:00'});submit({})",['8 de 21 dias','Retirada prevista'])
 }else if(mode==='alert'){
  await run(`tap('tab0');tap('diary3');const d=new Date(Date.now()+90000);submit({value:"Teste local",time:d.toTimeString().slice(0,5),notify:true})`,['Teste local'])
  console.log(await evaluate('JSON.parse(Device.load()).alarms.map(a=>[a.local,a.offset])'))
 }else if(mode==='restore'){
  await run('', ['Inserção pendente','Teste local'])
 }else{
  assert.equal(mode,'fixture','Pass fixture only on the disposable QA emulator')
  await run("reset(6);submit({date:iso(today-8),time:'09:00'});submit({})",['8 de 21 dias','Retirada prevista'])
  await run("tap('tab0');tap('edit');submit({start:iso(today-21),at:'23:59'})",['Hoje','Retirada prevista','23:59'])
  await run("tap('edit');submit({at:'00:00'})",['Retirada pendente','Lembrar em 30 min'])
  await run("tap('edit');submit({start:iso(today-23)})",['dias de atraso','Retirada pendente'])
  await run("tap('snooze')",['Aviso adiado'])
  await run("tap('close');tap('record');submit({actual:iso(today-2),time:'09:00'})",['Pausa','Inserção prevista','09:00'])
  assert.equal(await evaluate("due(current())-today"),5)
  assert(!await evaluate('JSON.parse(Device.load()).state.cycles.some(c=>c.snooze)'))
  assert.equal(await evaluate('JSON.parse(Device.load()).alarms.length'),2)
  await run("tap('edit');submit({out:iso(today-7),outAt:'23:59'})",['Hoje','Inserção prevista','23:59'])
  await run("tap('edit');submit({outAt:'00:00'})",['Inserção pendente'])
  await run("tap('edit');submit({out:iso(today-9)})",['dias de atraso','Inserção pendente'])
  let before=await evaluate('state.count')
  await run("tap('record');submit({time:'00:01'})",['Anel em uso','Retirada prevista'])
  assert.equal(await evaluate('state.count'),Math.max(0,before-1))
  await run("tap('undo')",['Inserção pendente'])
  assert.equal(await evaluate('state.count'),before)
 }
}finally{socket.close()}
