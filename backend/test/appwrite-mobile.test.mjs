import test from 'node:test';
import assert from 'node:assert/strict';
import {appwriteMobileRoute} from '../src/appwrite-mobile.mjs';
import {session,digest,now} from '../src/security.mjs';
import {database} from './d1-helper.mjs';
const route='/v1/mobile/appwrite/exchange';
const jwt='eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.c2lnbmF0dXJl';
const request=(headers={},method='POST')=>new Request('https://test.example'+route,{method,headers:{authorization:'Bearer '+jwt,'X-Expected-Appwrite-Subject':'student',...headers}});
const provider=id=>({fetcher:async()=>({ok:true,json:async()=>({$id:id,status:true,name:'Untrusted display name'})})});
const run=async(fn)=>{const DB=database();try{await fn({DB,AUTH_ENABLED:'true',APPWRITE_EXCHANGE_ENABLED:'true'});}finally{DB.close();}};
const count=(env,table)=>env.DB.raw.prepare('SELECT COUNT(*) AS n FROM '+table).get().n;
const map=(env,ref,role='student')=>env.DB.raw.prepare('INSERT INTO learners(id,account_ref,created_at,display_name,role,identity_verified) VALUES(?,?,?,?,?,?)').run('mapped-'+ref,ref,now(),'Reviewed name',role,0);
test('independent flags fail closed, even before network or database',async()=>{
 for(const config of [{AUTH_ENABLED:'false',APPWRITE_EXCHANGE_ENABLED:'true'},{AUTH_ENABLED:'true'},{AUTH_ENABLED:'true',APPWRITE_EXCHANGE_ENABLED:'false'}])
  await assert.rejects(appwriteMobileRoute(request(),config,route,{fetcher:()=>{throw Error('must not fetch')}}),/appwrite_exchange_not_enabled/);
 assert.equal(await appwriteMobileRoute(request(),{},'/v1/mobile/exchange'),null);
});
test('only native bearer requests accepted, rejects malformed tokens',()=>run(async env=>{
 const invalid={fetcher:()=>{throw Error('must not fetch')}};
 await assert.rejects(appwriteMobileRoute(request({origin:'https://test.example'}),env,route,invalid),/native_bearer_required/);
 await assert.rejects(appwriteMobileRoute(request({cookie:'any'}),env,route,invalid),/native_bearer_required/);
 await assert.rejects(appwriteMobileRoute(request({authorization:'Bearer fake'}),env,route,invalid),/invalid_identity_token/);
 await assert.rejects(appwriteMobileRoute(request({},'GET'),env,route,invalid),/method_not_allowed/);
 assert.equal(count(env,'sessions'),0);
}));
test('unmapped, privileged, suspended and unavailable identities cannot mint sessions',()=>run(async env=>{
 map(env,'appwrite:privileged','admin');
 await assert.rejects(appwriteMobileRoute(request({'X-Expected-Appwrite-Subject':'unmapped'}),env,route,provider('unmapped')),/appwrite_learner_mapping_required/);
 await assert.rejects(appwriteMobileRoute(request({'X-Expected-Appwrite-Subject':'privileged'}),env,route,provider('privileged')),/appwrite_learner_mapping_required/);
 await assert.rejects(appwriteMobileRoute(request(),env,route,{fetcher:async()=>({ok:true,json:async()=>({$id:'privileged',status:false})})}),/invalid_identity_account/);
 await assert.rejects(appwriteMobileRoute(request(),env,route,{fetcher:async()=>{throw Error('offline')}}),/identity_provider_unavailable/);
 assert.equal(count(env,'sessions'),0);
 assert.equal(count(env,'learners'),1);
}));
test('mapped student receives short hash-stored bearer without eligibility or identity escalation',()=>run(async env=>{
 map(env,'appwrite:student'); await assert.rejects(appwriteMobileRoute(request(),env,route,provider('different')),/appwrite_subject_changed/);
 const response=await appwriteMobileRoute(request(),env,route,provider('student'));
 assert.equal(response.headers.get('cache-control'),'no-store');
 const grant=await response.json();
 assert.equal(response.status,200);
 assert.equal(grant.expires_in,600); assert.equal(grant.subject,'student');
 assert.match(grant.access_token,/^[A-Za-z0-9_-]{43}$/);
 const stored=env.DB.raw.prepare('SELECT * FROM sessions').get();
 assert.equal(stored.token_hash,await digest(grant.access_token));
 assert.ok(stored.expires_at<=now()+600);
 const auth=new Request('https://test.example',{headers:{authorization:'Bearer '+grant.access_token}});
 const user=await session(auth,env);
 assert.equal(user.id,'mapped-appwrite:student');
 assert.equal(user.display_name,'Reviewed name');
 assert.equal(user.identity_verified,0);
 assert.equal(count(env,'eligibility'),0);
 assert.equal(stored.auth_source,'appwrite');
 assert.equal(stored.bound_account_ref,'appwrite:student');
 await assert.rejects(session(auth,{...env,APPWRITE_EXCHANGE_ENABLED:'false'}),/invalid_session/);
 env.DB.raw.prepare("UPDATE learners SET role='admin'").run();
 await assert.rejects(session(auth,env),/invalid_session/);
 env.DB.raw.prepare("UPDATE learners SET role='student',account_ref='appwrite:another'").run();
 await assert.rejects(session(auth,env),/invalid_session/);
 env.DB.raw.prepare("UPDATE learners SET account_ref='appwrite:student'").run();
 env.DB.raw.prepare('UPDATE sessions SET revoked=1').run();
 await assert.rejects(session(auth,env),/invalid_session/);
}));
test('rate limit protects provider from repeated exchange calls',()=>run(async env=>{
 let calls=0;
 const opts={fetcher:async()=>{calls++;return {ok:true,json:async()=>({$id:'unmapped',status:true})};}};
 for(let i=0;i<10;i++)await assert.rejects(appwriteMobileRoute(request({'X-Expected-Appwrite-Subject':'unmapped'}),env,route,opts),/appwrite_learner_mapping_required/);
 await assert.rejects(appwriteMobileRoute(request({'X-Expected-Appwrite-Subject':'unmapped'}),env,route,opts),/rate_limited/);
 assert.equal(calls,10);
}));