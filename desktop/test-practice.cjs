const assert = require('node:assert/strict');
const practice = require('./ui/practice.js');
const bank = require('../app/src/main/assets/mixed-practice.json');

assert.equal(bank.items.length, bank.topics.length * bank.perTopic);
assert.equal(new Set(bank.items.map(item=>item[0])).size, bank.items.length);
for (const [id,[prompt,options,answer,why]] of bank.items.entries()) {
  assert(prompt && why && options.length === 4 && new Set(options).size === 4);
  assert(options[answer]);
  const n = id % bank.perTopic + 1;
  const expected = [32 + 9*n, n%3===0 ? -n : n, (n+2)*(n+3)/2,
    ['Below pass','Pass','Pass','Distinction','Pass','Distinction','Invalid score','Below pass','Pass','Invalid score'][n-1],
    n+2, n%2===0 ? n+1 : -(n+1),
    ['Top-down design','Bottom-up design','Object-oriented design','Unit testing'][n%4===1?0:n%4===2?1:n%4===3?2:3],
    2**(n+1)];
  assert.equal(options[answer],String(expected[Math.floor(id/bank.perTopic)]),prompt);
}

let round;
const positions = new Set(), topics = new Set();
for(let trial=0; trial<1000; trial++){
  const previous = round;
  round=practice.draw(bank,previous);
  assert(practice.valid(round,bank));
  const saved=JSON.parse(JSON.stringify(round));
  assert.deepEqual(practice.order(4,saved.order),round.order);
  for (const id of round.ids){
    const [,options,correct]=bank.items[id];
    assert(!previous?.ids.includes(id));
    topics.add(Math.floor(id/bank.perTopic));
    const displayed=round.order.map(i=>options[i]);
    const slot=displayed.indexOf(options[correct]);
    assert.equal(round.order[slot],correct);
    positions.add(slot);
  }
}
assert.equal(positions.size,4);
assert.equal(topics.size,bank.topics.length);
assert(!practice.valid({...round,order:[0,0,2,3]},bank));
assert(!practice.valid({...round,step:6},bank));
assert(!practice.valid({...round,score:3},bank));
console.log('PASS: practice bank, 1000 rounds, restored order, coverage and answer mapping');
