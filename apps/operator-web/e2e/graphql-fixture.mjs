import { createServer } from 'node:http';
const registered = new Map();
let membership = "ORG_OWNER";
let organizationList = "SINGLE";
const currentOrg = { id: "org_fixture_a", name: "Test Operations", status: "ACTIVE" };
const otherOrg = { id: "org_fixture_b", name: "Other Operations", status: "ACTIVE" };
let ticketPagingConfigured = true;
let outboxPagingConfigured = true;
let maintenancePagingConfigured = true;
let slaPagingConfigured = true;
let riskPagingConfigured = true;
const fixtureFlags = Array.from({ length: 53 }, (_, index) => ({
 id:`frf-fixture-${index+1}`, organizationId:'org_fixture_a', ruleId:'rule-1', signalType:'DUPLICATE_START',
 subjectType:'SESSION', subjectId:`tx-${index+1}`, operationRef:`flag-op-${index+1}`, explanation:'Fixture risk flag',
 evidenceRedacted:'[REDACTED]',reviewStatus:'QUEUED',reviewerUserId:null,reviewDecision:null,reviewNote:null,
 createdAt:new Date(Date.UTC(2026,11,2,6) + index*1000).toISOString(),reviewedAt:null,adverseActionApplied:false,
}));
const fixtureMetrics = Array.from({ length: 53 }, (_, index) => ({
 id:`sla-m-${index+1}`, organizationId:'org_fixture_a', windowId:`win-${index+1}`, metricType:'AVAILABILITY',
 numerator:index === 52 ? 0 : 9, denominator:index === 52 ? 0 : 10, ratioBps:index === 52 ? null : 9000,
 sampleSize:index === 52 ? 0 : 10, insufficientData:index === 52, provenance:'fixture',
 computedAt:new Date(Date.UTC(2026,11,2,6) + index*1000).toISOString(), publicUptimeClaimAllowed:false,
}));
const fixtureAlerts = Array.from({ length: 53 }, (_, index) => ({
 id: `alert-${index + 1}`, organizationId: 'org_fixture_a', stationId: 'CP-1', evseId: null,
 ruleCode: 'STALE_TELEMETRY_BURST', severity: 'MEDIUM', evidence: `Fixture alert ${index + 1}`,
 sampleSize: 3, mode: 'SHADOW', reviewStatus: index === 52 ? 'DISMISSED' : 'PENDING',
 createdAt: new Date(Date.UTC(2026,11,2) + index*1000).toISOString(),
 reviewedAt: index === 52 ? '2026-12-02T01:00:00Z' : null, automatedShutdownAllowed: false,
}));
const fixtureNotices = Array.from({ length: 53 }, (_, index) => ({
 id: `notice-${index + 1}`, organizationId: 'org_fixture_a', recipientSubjectId: `recipient-${index + 1}`,
 channel: 'EMAIL', eventType: 'SUPPORT_UPDATE', locale: 'en', templateKey: 'support', payloadRedacted: '{}',
 status: 'SENT_LOCAL', attemptCount: 1, lastError: null,
 createdAt: new Date(Date.UTC(2026,11,2) - index*1000).toISOString(), updatedAt: '2026-12-02T01:00:00Z',
 paidProviderMode: 'DISABLED', remoteDeliveryClaimed: false,
}));
const fixtureTickets = Array.from({ length: 61 }, (_, index) => ({
 id:`tkt-fixture-${index+1}`, organizationId:'org_fixture_a', referenceCode:`OPS-2026-${String(index+1).padStart(4,"0")}`,
 source:'OPERATOR_REPORT', severity:'HIGH', status:'OPEN', stationId:'CP-1', transactionId:null, connectorKey:null,
 subject:'Fixture charger offline report', details:null, ownerSubjectId:'user-fixture', assigneeSubjectId:null,
 version:1, createdAt:'2026-12-01T06:00:00Z', updatedAt:new Date(Date.UTC(2026,11,2,6,5) - index*1000).toISOString(),
 resolvedAt:null, closedAt:null, partnerIntegrationMode:'DISABLED'
}));
const station = {id:'CP-1',name:'Colombo Central',status:'ONLINE'};
const transaction = {stationId:'CP-1',transactionId:'TX-1',evseId:1,connectorId:1,status:'ENDED',startedAt:'2026-10-08T08:00:00Z',endedAt:'2026-10-08T09:00:00Z',lastSequenceNumber:2};
const completeness = {status:'COMPLETE',firstSequenceNumber:0,lastSequenceNumber:2,missingSequenceNumbers:[]};
createServer(async (req,res) => {
 const url = new URL(req.url, "http://127.0.0.1");
 if (url.pathname === "/__organizations" && req.method === "POST") {
  const state = url.searchParams.get("state");
  if (!["SINGLE", "EMPTY", "UNAVAILABLE", "MALFORMED", "ALTERNATIVE", "MULTIPLE"].includes(state)) {
   res.writeHead(400).end();
   return;
  }
  organizationList = state;
  res.writeHead(204).end();
  return;
 }
 if (url.pathname === "/__risk-pagination" && req.method === "POST") {
  riskPagingConfigured = url.searchParams.get("configured") !== "false";
  res.writeHead(204).end();
  return;
 }
 if (url.pathname === "/__sla-pagination" && req.method === "POST") {
  slaPagingConfigured = url.searchParams.get("configured") !== "false";
  res.writeHead(204).end();
  return;
 }
 if (url.pathname === "/__maintenance-pagination" && req.method === "POST") {
  maintenancePagingConfigured = url.searchParams.get("configured") !== "false";
  res.writeHead(204).end();
  return;
 }
 if (url.pathname === "/__outbox-pagination" && req.method === "POST") {
  outboxPagingConfigured = url.searchParams.get("configured") !== "false";
  res.writeHead(204).end();
  return;
 }
 if (url.pathname === "/__ticket-pagination" && req.method === "POST") {
  ticketPagingConfigured = url.searchParams.get("configured") !== "false";
  res.writeHead(204).end();
  return;
 }
 if (url.pathname === "/__membership" && req.method === "POST") {
  const state = url.searchParams.get("state");
  if (!["ORG_OWNER", "SUPPORT", "REVOKED", "UNAVAILABLE"].includes(state)) {
   res.writeHead(400).end();
   return;
  }
  membership = state;
  res.writeHead(204).end();
  return;
 }
 if (url.pathname === "/api/operator/organization-access") {
  const organizationId = url.searchParams.get("organizationId");
  const hasMembership = organizationId === currentOrg.id ||
    (organizationId === otherOrg.id && ["ALTERNATIVE", "MULTIPLE"].includes(organizationList));
  if (!hasMembership || !req.headers.authorization?.startsWith("Bearer ")) {
   res.writeHead(403).end();
   return;
  }
  if (membership === "REVOKED" || membership === "UNAVAILABLE") {
   res.writeHead(membership === "REVOKED" ? 403 : 503).end();
   return;
  }
  res.setHeader("Content-Type", "application/json");
  res.end(JSON.stringify({organizationId, role: membership}));
  return;
 }
 if(req.url === '/health') {res.end('ok');return;}
 if(req.url === '/__reset' && req.method === 'POST') {registered.clear();res.end('ok');return;}
 let body='';for await(const chunk of req) body+=chunk;
 const {query,variables={}}=JSON.parse(body);
 let data;
 if(query.includes('GetOrganizations')) {
  if (organizationList === "UNAVAILABLE") { res.writeHead(503).end(); return; }
  const organizations = {
   SINGLE: [currentOrg],
   EMPTY: [],
   MALFORMED: [null],
   ALTERNATIVE: [otherOrg],
   MULTIPLE: [currentOrg, otherOrg, { id: "inactive-fixture", name: "Inactive", status: "INACTIVE" }],
  };
  data = {organizations: organizations[organizationList]};
 }
 else if(query.includes('OperatorRegister')) {
  const input=variables.input;
  if(registered.has(input.id)) {res.setHeader('Content-Type','application/json');res.end(JSON.stringify({errors:[{message:`Station already exists: ${input.id}`}]}));return;}
  const created={...input,status:'OFFLINE'};registered.set(input.id,created);data={registerStation:created};
 } else if(query.includes('OperatorStatuses')) {
  if(variables.after==='failure') {res.writeHead(503);res.end();return;}
  data={stationStatuses:{edges:variables.after ? [] : [{node:{stationId:'CP-1',currentStatus:variables.status ?? 'ONLINE',statusChangedAt:'2026-10-08T08:00:00Z',updatedAt:'2026-10-08T08:00:01Z'}}],pageInfo:{hasNextPage:!variables.after,endCursor:variables.after ? null : 'cursor-2'}}};
 } else if(query.includes('OperatorStations')) data={stations:[station,{id:"CP-2",name:"Kandy Depot",status:"OFFLINE"},...registered.values()]};
 else if(query.includes('OperatorStation(')) data={station:registered.get(variables.id) ?? (['CP-1','CP%1'].includes(variables.id)?{...station,id:variables.id}:null),stationConnectors:[{evseId:1,connectorId:1,status:'AVAILABLE',statusUpdatedAt:'2026-10-08T09:00:00Z'}],stationTransactions:[transaction]};
 else if(query.includes('OperatorNetworkTransactionPage')) data={networkTransactionPage:{content:[{transaction,completeness}],page:variables.page,size:variables.size,totalElements:1,totalPages:1,hasNext:false}};
 else if(query.includes('OperatorTransactionData')) data={transactionCompleteness:completeness,transactionMeterSamples:[]};
 else if(query.includes('OperatorTransaction(')) data={transaction:['TX-1','TX%1'].includes(variables.transactionId)?{...transaction,transactionId:variables.transactionId}:null};
 else if(query.includes('OperatorOperationalTickets')) {
  if (variables.organizationId !== 'org_fixture_a' || !req.headers.authorization?.startsWith('Bearer ')) {
   res.writeHead(403).end();return;
  }
  const operationalTicketPartnerMode = {partnerIntegrationMode:'DISABLED',partnerBridgeEnabled:false,observabilityAutoIntakeEnabled:false};
  if (query.includes('OperatorOperationalTicketsLegacy')) {
   data = { operationalTicketPartnerMode, operationalTickets: fixtureTickets.slice(0, 50) };
  } else if (!ticketPagingConfigured) {
   res.setHeader('Content-Type','application/json');
   res.end(JSON.stringify({errors:[{extensions:{code:'TICKET_CURSOR_UNCONFIGURED'}}]}));return;
  } else {
   const pageStarts = [null, 'cursor-two', 'cursor-three', 'cursor-four'];
   const page = pageStarts.indexOf(variables.after);
   if (page === -1) {
    res.setHeader('Content-Type','application/json');
    res.end(JSON.stringify({errors:[{message:'Invalid operational ticket cursor',extensions:{code:'BAD_REQUEST'}}]}));return;
   }
   const offset = page * 20;
   data = { operationalTicketPartnerMode, operationalTicketConnection:{
    nodes:fixtureTickets.slice(offset, offset+20),
    pageInfo:{hasNextPage:offset+20<fixtureTickets.length,endCursor:pageStarts[page+1]??'last-cursor'}
   } };
  }
 }
 else if(query.includes('OperatorNotificationOutbox')) {
  if (variables.organizationId !== 'org_fixture_a' || !req.headers.authorization?.startsWith('Bearer ')) {
   res.writeHead(403).end();return;
  }
  const notificationProviderStatus = {paidProviderMode:'DISABLED', paidProviderEnabled:false, remoteDeliveryClaimAllowed:false};
  if (query.includes('OperatorNotificationOutboxLegacy')) {
   data = {notificationProviderStatus, notificationOutbox:fixtureNotices.slice(0,50)};
  } else {
   const starts = [null, 'outbox-two', 'outbox-three'];
   const index = starts.indexOf(variables.after);
   if (!outboxPagingConfigured || index === -1) {
    const error = outboxPagingConfigured
      ? {message:'Invalid notification outbox cursor',extensions:{code:'BAD_REQUEST'}}
      : {extensions:{code:'NOTIFICATION_OUTBOX_CURSOR_UNCONFIGURED'}};
    res.setHeader('Content-Type','application/json');
    res.end(JSON.stringify({errors:[error]}));return;
   }
   data = {notificationProviderStatus, notificationOutboxConnection:{
    nodes: fixtureNotices.slice(index*20, (index+1)*20),
    pageInfo: {hasNextPage: index+1 < starts.length, endCursor: starts[index+1] ?? 'outbox-end'},
   }};
  }
 }
 else if(query.includes('OperatorPredictiveMaintenance')) {
  if (variables.organizationId !== 'org_fixture_a' || !req.headers.authorization?.startsWith('Bearer ')) {
   res.writeHead(403).end();return;
  }
  const predictiveMaintenanceStatus = {automatedShutdownMode:'DISABLED',automatedShutdownAllowed:false,alertMode:'SHADOW'};
  if (query.includes('OperatorPredictiveMaintenanceLegacy')) {
   data = {predictiveMaintenanceStatus, maintenanceAnomalyAlerts:fixtureAlerts.slice(0,50)};
  } else {
   const starts = [null, 'maintenance-two', 'maintenance-three'];
   const index = starts.indexOf(variables.after);
   if (!maintenancePagingConfigured || index === -1) {
    const error = maintenancePagingConfigured
      ? {message:'Invalid maintenance alert cursor',extensions:{code:'BAD_REQUEST'}}
      : {extensions:{code:'MAINTENANCE_ALERT_CURSOR_UNCONFIGURED'}};
    res.setHeader('Content-Type','application/json');
    res.end(JSON.stringify({errors:[error]}));return;
   }
   data = {predictiveMaintenanceStatus, maintenanceAnomalyAlertConnection:{
    nodes: fixtureAlerts.slice(index*20, (index+1)*20),
    pageInfo: {hasNextPage: index+1 < starts.length, endCursor: starts[index+1] ?? 'maintenance-end'},
   }};
  }
 }
 else if(query.includes('OperatorFleetPortal')) data={
  fleetPortalStatus:{financeViewMode:'DISABLED',financeViewsEnabled:false,readinessClaimAllowed:false},
  fleets:[{id:'flt-fixture-1',organizationId:'org_fixture_a',name:'Colombo Depot Fleet',status:'ACTIVE',createdAt:'2026-12-01T00:00:00Z',updatedAt:'2026-12-02T00:00:00Z'}]
 };
 else if(query.includes('OperatorFraudRiskQueue')) {
  if (variables.organizationId !== 'org_fixture_a' || !req.headers.authorization?.startsWith('Bearer ')) {
   res.writeHead(403).end();return;
  }
  const fraudRiskStatus = {adverseActionMode:'DISABLED',adverseActionAllowed:false,manualReviewRequired:true};
  if (query.includes('OperatorFraudRiskQueueLegacy')) {
   data = {fraudRiskStatus,fraudRiskQueue:fixtureFlags.slice(0,variables.first)};
  } else {
   const starts = Array.from({ length: Math.ceil(fixtureFlags.length / variables.first) },
     (_, page) => page === 0 ? null : `risk-${page * variables.first}`);
   const index = starts.indexOf(variables.after);
   if (!riskPagingConfigured || index === -1) {
    const error = riskPagingConfigured
      ? {message:'Invalid fraud risk queue cursor',extensions:{code:'BAD_REQUEST'}}
      : {extensions:{code:'FRAUD_RISK_QUEUE_CURSOR_UNCONFIGURED'}};
    res.setHeader('Content-Type','application/json');
    res.end(JSON.stringify({errors:[error]}));return;
   }
   data = {fraudRiskStatus, fraudRiskQueueConnection:{
    nodes: fixtureFlags.slice(index*variables.first, (index+1)*variables.first),
    pageInfo: {hasNextPage: index+1 < starts.length, endCursor: starts[index+1] ?? 'risk-end'},
   }};
  }
 }
 else if(query.includes('OperatorSlaAnalytics')) {
  if (variables.organizationId !== 'org_fixture_a' || !req.headers.authorization?.startsWith('Bearer ')) {
   res.writeHead(403).end();return;
  }
  const slaAnalyticsStatus = {publicUptimeClaimMode:'DISABLED',publicUptimeClaimAllowed:false,zeroDenominatorCountsAsPerfect:false};
  if (query.includes('OperatorSlaAnalyticsLegacy')) {
   data = {slaAnalyticsStatus,slaMetrics:fixtureMetrics.slice(0,50)};
  } else {
   const starts = [null, 'sla-two', 'sla-three'];
   const index = starts.indexOf(variables.after);
   if (!slaPagingConfigured || index === -1) {
    const error = slaPagingConfigured
      ? {message:'Invalid sla metric cursor',extensions:{code:'BAD_REQUEST'}}
      : {extensions:{code:'SLA_METRIC_CURSOR_UNCONFIGURED'}};
    res.setHeader('Content-Type','application/json');
    res.end(JSON.stringify({errors:[error]}));return;
   }
   data = {slaAnalyticsStatus, slaMetricConnection:{
    nodes: fixtureMetrics.slice(index*20, (index+1)*20),
    pageInfo: {hasNextPage: index+1 < starts.length, endCursor: starts[index+1] ?? 'sla-end'},
   }};
  }
 }
 else {res.writeHead(400);res.end('Unexpected query');return;}
 res.setHeader('Content-Type','application/json');res.end(JSON.stringify({data}));
}).listen(4311,'127.0.0.1');
