import {ApiError} from './policy.mjs';
import {verifyAppwriteIdentity} from './appwrite-identity.mjs';
import {digest,limit,now,randomToken} from './security.mjs';

// Deliberately shorter than an Appwrite JWT's normal 15-minute lifetime.
// Cloudflare sessions are independently revoked; a mobile client must
// discard its session on account/guest switch or logout.
const TTL=600;

export async function appwriteMobileRoute(request,env,path,options={}) {
  if(path!=='/v1/mobile/appwrite/exchange')return null;
  if(env.AUTH_ENABLED!=='true'||env.APPWRITE_EXCHANGE_ENABLED!=='true')
    throw new ApiError(503,'appwrite_exchange_not_enabled');
  if(request.method!=='POST')throw new ApiError(405,'method_not_allowed');
  // This is a bearer-only, native-client endpoint: no browser cookie or
  // user-supplied subject, role, display name, or eligibility is accepted.
  if(request.headers.has('origin')||request.headers.has('cookie'))
    throw new ApiError(403,'native_bearer_required');
  const jwt=request.headers.get('authorization')?.match(/^Bearer ([A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+)$/)?.[1];
  if(!jwt||jwt.length>8192)throw new ApiError(401,'invalid_identity_token');
  await limit(request,env,'appwrite_exchange',10);
  const identity=await verifyAppwriteIdentity(jwt,options);
  // A client-supplied expected subject is a race guard only, never evidence.
  // Do not mint a grant if an account switch changed the JWT's owner.
  if(request.headers.get('X-Expected-Appwrite-Subject')!==identity.subject)
    throw new ApiError(403,'appwrite_subject_changed');
  // Mapping is intentionally operator-provisioned. Never link by email/name,
  // auto-create accounts, change an official name or grant exam eligibility.
  const row=await env.DB.prepare("SELECT id FROM learners WHERE account_ref=? AND role='student'").bind(identity.externalRef).first();
  if(!row)throw new ApiError(403,'appwrite_learner_mapping_required');
  const token=randomToken(),hash=await digest(token),time=now();
  // Atomic insertion rechecks role and account reference to fail closed
  // against a concurrent admin remapping. Tokens themselves remain hashed.
  const issued=await env.DB.prepare("INSERT INTO sessions(token_hash,learner_id,expires_at,auth_source,bound_account_ref) SELECT ?,id,?,'appwrite',account_ref FROM learners WHERE id=? AND account_ref=? AND role='student' RETURNING learner_id")
    .bind(hash,time+TTL,row.id,identity.externalRef).first();
  if(!issued)throw new ApiError(403,'appwrite_learner_mapping_required');
  return Response.json({access_token:token,token_type:'Bearer',expires_in:TTL,subject:identity.subject},
    {headers:{'Cache-Control':'no-store','X-Content-Type-Options':'nosniff'}});
}