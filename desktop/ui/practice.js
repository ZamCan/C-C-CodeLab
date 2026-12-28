'use strict';

// Keep answer IDs independent of their on-screen positions. The presented order
// belongs to the current attempt, including Back, reload and retry.
const practice = (() => {
  const buffer = new Uint32Array(1);
  function pick(n) {
    const limit = 2 ** 32 - (2 ** 32 % n);
    do { globalThis.crypto.getRandomValues(buffer); } while (buffer[0] >= limit);
    return buffer[0] % n;
  }

  function order(n, saved) {
    if (Array.isArray(saved) && saved.length === n && new Set(saved).size === n &&
        saved.every(i => Number.isInteger(i) && i >= 0 && i < n)) return saved;
    const ids = Array.from({length:n}, (_,i)=>i);
    for(let i=n-1; i>0; i--){
      const j=pick(i+1);
      [ids[i],ids[j]]=[ids[j],ids[i]];
    }
    return ids;
  }

  function draw(bank, previous) {
    const ids=order(bank.topics.length).slice(0,5).map(topic=>{
      const choices=Array.from({length:bank.perTopic},(_,i)=>topic*bank.perTopic+i)
        .filter(id=>!previous?.ids.includes(id));
      return choices[pick(choices.length)];
    });
    return {ids, step:0, score:0, selected:null, checked:false, order:order(4)};
  }

  function valid(round, bank) {
    const index=(v,n)=>Number.isInteger(v)&&v>=0&&v<n;
    return round && Array.isArray(round.ids) && round.ids.length===5 &&
      round.ids.every(id=>index(id,bank.items.length)) &&
      new Set(round.ids.map(id=>Math.floor(id/bank.perTopic))).size===5 &&
      index(round.step,6) && typeof round.checked==='boolean' &&
      (round.step<5 || (!round.checked && round.selected===null)) &&
      index(round.score,Math.min(5,round.step+Number(round.checked))+1) &&
      (index(round.selected,4)||(!round.checked&&round.selected===null)) &&
      order(4,round.order)===round.order;
  }

  function attach(){
    const modal=document.getElementById('mixed');
    const area=modal.querySelector('section');
    const start=document.getElementById('openMixed');
    const key='mixed-practice-v1';
    let bank,round;
    function save(){
      try{localStorage.setItem(key,JSON.stringify(round))}
      catch{modal.querySelector('small').textContent='Progress could not be saved to this device.'}
    }
    function put(tag,text,cls=''){
      const el=document.createElement(tag);
      el.textContent=text; el.className=cls;area.append(el);return el;
    }
    function render(){
      area.replaceChildren();
      save();
      if(round.step===5){
        put('h2',round.score+' of 5 correct');
        put('p','The next round uses different questions. Your lesson progress stays unchanged.');
        put('button','New round','primary').onclick=()=>{round=draw(bank,round);render()};
        return;
      }
      const id=round.ids[round.step];
      const [prompt,choices,right,why]=bank.items[id];
      put('p',(round.step+1)+' / 5   ·   '+bank.topics[Math.floor(id/bank.perTopic)]);
      put('h2',prompt);
      const buttons=round.order.map(i=>{
        const b=put('button',choices[i],'option');
        b.setAttribute('aria-pressed',String(round.selected===i));
        b.disabled=round.checked;
        b.onclick=()=>{
          round.selected=i;
          buttons.forEach((el,j)=>el.setAttribute('aria-pressed',String(round.order[j]===i)));
          check.disabled=false;save();
        };
        return b;
      });
      if(round.checked){
        const ok=round.selected===right;
        put('p',(ok?'Correct. ':'Review. ')+why,ok?'correct':'error').setAttribute('role','status');
      }
      const check=put('button',round.checked?(round.step===4?'Finish':'Next'):'Check','primary');
      check.disabled=round.selected===null;
      check.onclick=()=>{
        if(round.checked){
          round.step++;round.checked=false;round.selected=null;round.order=order(4);
        }else if(round.selected!==null){
          round.checked=true;
          if(round.selected===right)round.score++;
        }
        render();
      };
    }
    start.onclick=async()=>{
      modal.showModal();
      area.textContent='Opening practice…';
      if(!bank){
        try{
          const response=await fetch('mixed-practice.json');
          if(!response.ok)throw Error();
          bank=await response.json();
        }catch{area.textContent='Could not load the practice questions. Close and retry.';return}
        try{round=JSON.parse(localStorage.getItem(key))}catch{}
      }
      if(!valid(round,bank))round=draw(bank);
      render();
    };
    modal.addEventListener('keydown',event=>event.stopPropagation());
  }
  return {order,draw,valid,attach};
})();
if (typeof module !== 'undefined') module.exports=practice;
