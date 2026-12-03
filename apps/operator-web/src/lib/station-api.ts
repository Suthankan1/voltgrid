import { getAuthHeaders, getMutationAuthHeaders } from "./auth";

export type StationStatus = "ONLINE" | "OFFLINE";

export type Station = {
  id: string;
  name: string;
  status: StationStatus;
  organizationId?: string | null;
};

type StationsQueryResponse = {
  data?: {
    stations: Station[];
  };
  errors?: Array<{
    message: string;
  }>;
};

export type StationSnapshot =
  | {
      state: "live";
      stations: Station[];
    }
  | {
      state: "unavailable";
      stations: [];
      message: string;
    };

const STATIONS_QUERY = `
  query OperatorStations {
    stations {
      id
      name
      status
    }
  }
`;

export async function getStationSnapshot(): Promise<StationSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;

  if (!endpoint) {
    return {
      state: "unavailable",
      stations: [],
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: STATIONS_QUERY,
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        stations: [],
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload =
      (await response.json()) as StationsQueryResponse;

    if (!Array.isArray(payload.data?.stations) || !payload.data.stations.every(validStation)) throw new Error("Missing station list");

    if (payload.errors?.length) {
      return {
        state: "unavailable",
        stations: [],
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    return {
      state: "live",
      stations: payload.data?.stations ?? [],
    };
  } catch {
    return {
      state: "unavailable",
      stations: [],
      message: "Station API could not be reached.",
    };
  }
}

export type ConnectorStatus =
  | "AVAILABLE"
  | "OCCUPIED"
  | "RESERVED"
  | "UNAVAILABLE"
  | "FAULTED";

export type StatusFreshness = "FRESH" | "STALE" | "UNKNOWN";

export type StationConnector = {
  evseId: number;
  connectorId: number;
  status: ConnectorStatus;
  statusUpdatedAt: string;
  supportedCommandsJson?: string | null;
  definitivelyAvailable?: boolean | null;
  statusFreshness?: StatusFreshness | string | null;
  /** CORE-03 optional capability; null/omitted means unknown. */
  connectorStandard?: string | null;
  powerType?: string | null;
  ratedCurrentAmps?: number | null;
  ratedPowerKw?: number | null;
  capabilitySource?: string | null;
  capabilityVerifiedAt?: string | null;
  capabilityVersion?: number | null;
};

export type StationCommandStatus =
  | "REQUESTED"
  | "PENDING"
  | "ACCEPTED"
  | "REJECTED"
  | "TIMED_OUT"
  | "UNCERTAIN"
  | "OBSERVED"
  | "FAILED";

export type StationCommand = {
  id: string;
  stationId: string;
  action: string;
  status: StationCommandStatus | string;
  idempotencyKey?: string | null;
  transactionId?: string | null;
  evseId?: number | null;
  remoteStartId?: number | null;
  requestedAt?: string | null;
  expiresAt?: string | null;
  respondedAt?: string | null;
  observedAt?: string | null;
};

export type TransactionStatus = "ACTIVE" | "ENDED";

export type ChargingTransaction = {
  stationId: string;
  transactionId: string;
  evseId: number;
  connectorId: number;
  status: TransactionStatus;
  startedAt: string;
  endedAt: string | null;
  lastSequenceNumber: number;
};

type StationDetailQueryResponse = {
  data?: {
    station?: Station | null;
    stationConnectors?: StationConnector[] | null;
    stationTransactions?: ChargingTransaction[] | null;
  };
  errors?: Array<{
    message: string;
    path?: Array<string | number>;
  }>;
};

export type StationDetailSectionResult<T> =
  | {
      state: "live";
      items: T[];
    }
  | {
      state: "unavailable";
      items: [];
      message: string;
    };

export type StationPageDataSnapshot =
  | {
      state: "not-found";
    }
  | {
      state: "unavailable";
      message: string;
    }
  | {
      state: "live";
      station: Station;
      connectors: StationDetailSectionResult<StationConnector>;
      transactions: StationDetailSectionResult<ChargingTransaction>;
    };

export type StationDetailSnapshot =
  | {
      state: "live";
      station: Station | null;
      connectors: StationConnector[];
      transactions: ChargingTransaction[];
    }
  | {
      state: "unavailable";
      station: null;
      connectors: [];
      transactions: [];
      message: string;
    };

const STATION_DETAIL_QUERY = `
  query OperatorStation($id: ID!) {
    station(id: $id) {
      id
      name
      status
      organizationId
    }

    stationConnectors(stationId: $id) {
      evseId
      connectorId
      status
      statusUpdatedAt
      supportedCommandsJson
      definitivelyAvailable
      statusFreshness
      connectorStandard
      powerType
      ratedCurrentAmps
      ratedPowerKw
      capabilitySource
      capabilityVerifiedAt
      capabilityVersion
    }

    stationTransactions(stationId: $id) {
      stationId
      transactionId
      evseId
      connectorId
      status
      startedAt
      endedAt
      lastSequenceNumber
    }
  }
`;

export async function getStationDetail(
  stationId: string,
): Promise<StationDetailSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;

  if (!endpoint) {
    return {
      state: "unavailable",
      station: null,
      connectors: [],
      transactions: [],
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: STATION_DETAIL_QUERY,
        variables: {
          id: stationId,
        },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        station: null,
        connectors: [],
        transactions: [],
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload =
      (await response.json()) as StationDetailQueryResponse;

    if (!payload.data || !("station" in payload.data) || (payload.data.station !== null && !validStation(payload.data.station)) || !Array.isArray(payload.data.stationConnectors) || !payload.data.stationConnectors.every(validConnector) || !Array.isArray(payload.data.stationTransactions) || !payload.data.stationTransactions.every(validTransaction)) throw new Error("Missing station detail");

    if (payload.errors?.length) {
      return {
        state: "unavailable",
        station: null,
        connectors: [],
        transactions: [],
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    return {
      state: "live",
      station: payload.data?.station ?? null,
      connectors: payload.data?.stationConnectors ?? [],
      transactions: payload.data?.stationTransactions ?? [],
    };
  } catch {
    return {
      state: "unavailable",
      station: null,
      connectors: [],
      transactions: [],
      message: "Station API could not be reached.",
    };
  }
}

/**
 * Fetches station identity, connectors, and sessions in a single GraphQL request while
 * preserving independent partial-failure semantics for connectors and sessions.
 */
export async function getStationPageData(
  stationId: string,
): Promise<StationPageDataSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;

  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: STATION_DETAIL_QUERY,
        variables: {
          id: stationId,
        },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload =
      (await response.json()) as StationDetailQueryResponse;

    const { errorFields, hasUnpathedError, hasAnyError } =
      extractGraphqlErrorState(payload.errors);

    const data = payload.data;
    if (!data || !("station" in data)) {
      return {
        state: "unavailable",
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    if (
      errorFields.has("station") ||
      (hasAnyError && data.station === null)
    ) {
      return {
        state: "unavailable",
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    if (data.station === null) {
      return { state: "not-found" };
    }

    if (!data.station || !validStation(data.station)) {
      return {
        state: "unavailable",
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    const connectorsValid =
      !hasUnpathedError &&
      !errorFields.has("stationConnectors") &&
      Array.isArray(data.stationConnectors) &&
      data.stationConnectors.every(validConnector);

    const connectors: StationDetailSectionResult<StationConnector> =
      connectorsValid && Array.isArray(data.stationConnectors)
        ? { state: "live", items: data.stationConnectors }
        : {
            state: "unavailable",
            items: [],
            message: "Charging equipment data could not be loaded.",
          };

    const transactionsValid =
      !hasUnpathedError &&
      !errorFields.has("stationTransactions") &&
      Array.isArray(data.stationTransactions) &&
      data.stationTransactions.every(validTransaction);

    const transactions: StationDetailSectionResult<ChargingTransaction> =
      transactionsValid && Array.isArray(data.stationTransactions)
        ? { state: "live", items: data.stationTransactions }
        : {
            state: "unavailable",
            items: [],
            message: "Charging session history could not be loaded.",
          };

    return {
      state: "live",
      station: data.station,
      connectors,
      transactions,
    };
  } catch {
    return {
      state: "unavailable",
      message: "Station API could not be reached.",
    };
  }
}

export type TransactionDataStatus =
  | "IN_PROGRESS"
  | "COMPLETE"
  | "INCOMPLETE"
  | "UNBOUNDED_SEQUENCE_GAP"
  | "UNKNOWN";

export type TransactionCompleteness = {
  status: TransactionDataStatus;
  firstSequenceNumber: number | null;
  lastSequenceNumber: number;
  missingSequenceNumbers: number[];
};

export type NetworkTransaction = {
  transaction: ChargingTransaction;
  completeness: TransactionCompleteness;
};

type NetworkTransactionsResponse = {
  data?: {
    networkTransactions: NetworkTransaction[];
  };
  errors?: Array<{
    message: string;
  }>;
};

export type NetworkTransactionSnapshot =
  | {
      state: "live";
      transactions: NetworkTransaction[];
    }
  | {
      state: "unavailable";
      transactions: [];
      message: string;
    };

const NETWORK_TRANSACTIONS_QUERY = `
  query OperatorNetworkTransactions {
    networkTransactions {
      transaction {
        stationId
        transactionId
        evseId
        connectorId
        status
        startedAt
        endedAt
        lastSequenceNumber
      }

      completeness {
        status
        firstSequenceNumber
        lastSequenceNumber
        missingSequenceNumbers
      }
    }
  }
`;

export async function getNetworkTransactions(): Promise<NetworkTransactionSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;

  if (!endpoint) {
    return {
      state: "unavailable",
      transactions: [],
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: NETWORK_TRANSACTIONS_QUERY,
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        transactions: [],
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload =
      (await response.json()) as NetworkTransactionsResponse;

    if (!Array.isArray(payload.data?.networkTransactions) || !payload.data.networkTransactions.every(validNetworkTransaction)) throw new Error("Missing transaction list");

    if (payload.errors?.length) {
      return {
        state: "unavailable",
        transactions: [],
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    return {
      state: "live",
      transactions:
        payload.data?.networkTransactions ?? [],
    };
  } catch {
    return {
      state: "unavailable",
      transactions: [],
      message: "Station API could not be reached.",
    };
  }
}

export type NetworkTransactionPage = {
  content: NetworkTransaction[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
};

export type NetworkTransactionPageFilters = {
  stationId?: string;
  transactionId?: string;
  integrityStatus?: TransactionDataStatus;
};

type NetworkTransactionPageResponse = {
  data?: {
    networkTransactionPage: NetworkTransactionPage;
  };
  errors?: Array<{
    message: string;
  }>;
};

export type NetworkTransactionPageSnapshot =
  | {
      state: "live";
      transactions: NetworkTransaction[];
      page: number;
      size: number;
      totalElements: number;
      totalPages: number;
      hasNext: boolean;
    }
  | {
      state: "unavailable";
      transactions: [];
      page: number;
      size: number;
      totalElements: 0;
      totalPages: 0;
      hasNext: false;
      message: string;
    };

const NETWORK_TRANSACTION_PAGE_QUERY = `
  query OperatorNetworkTransactionPage(
    $page: Int!
    $size: Int!
    $stationId: ID
    $transactionId: String
    $integrityStatus: TransactionDataStatus
  ) {
    networkTransactionPage(
      page: $page
      size: $size
      stationId: $stationId
      transactionId: $transactionId
      integrityStatus: $integrityStatus
    ) {
      content {
        transaction {
          stationId
          transactionId
          evseId
          connectorId
          status
          startedAt
          endedAt
          lastSequenceNumber
        }

        completeness {
          status
          firstSequenceNumber
          lastSequenceNumber
          missingSequenceNumbers
        }
      }

      page
      size
      totalElements
      totalPages
      hasNext
    }
  }
`;

export async function getNetworkTransactionPage(
  page: number,
  size: number,
  filters: NetworkTransactionPageFilters = {},
): Promise<NetworkTransactionPageSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;

  if (!endpoint) {
    return {
      state: "unavailable",
      transactions: [],
      page,
      size,
      totalElements: 0,
      totalPages: 0,
      hasNext: false,
      message: "Station API is not configured.",
    };
  }

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: NETWORK_TRANSACTION_PAGE_QUERY,
        variables: {
          page,
          size,
          stationId: normalizeOptionalFilter(
            filters.stationId,
          ),
          transactionId: normalizeOptionalFilter(
            filters.transactionId,
          ),
          integrityStatus:
            filters.integrityStatus ?? null,
        },
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!response.ok) {
      return {
        state: "unavailable",
        transactions: [],
        page,
        size,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        message: `Station API returned HTTP ${response.status}.`,
      };
    }

    const payload =
      (await response.json()) as NetworkTransactionPageResponse;

    if (!validTransactionPage(payload.data?.networkTransactionPage)) throw new Error("Missing transaction page");

    if (payload.errors?.length) {
      return {
        state: "unavailable",
        transactions: [],
        page,
        size,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    const transactionPage =
      payload.data?.networkTransactionPage;

    if (!transactionPage) {
      return {
        state: "unavailable",
        transactions: [],
        page,
        size,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        message:
          "Network transaction page was not returned.",
      };
    }

    return {
      state: "live",
      transactions: transactionPage.content ?? [],
      page: transactionPage.page,
      size: transactionPage.size,
      totalElements: transactionPage.totalElements,
      totalPages: transactionPage.totalPages,
      hasNext: transactionPage.hasNext,
    };
  } catch {
    return {
      state: "unavailable",
      transactions: [],
      page,
      size,
      totalElements: 0,
      totalPages: 0,
      hasNext: false,
      message: "Station API could not be reached.",
    };
  }
}

function normalizeOptionalFilter(
  value: string | undefined,
): string | null {
  if (value === undefined) {
    return null;
  }

  const normalized = value.trim();

  return normalized.length > 0
    ? normalized
    : null;
}

export type TransactionMeterSample = {
  sequenceNumber: number;
  sampledAt: string;
  value: string;
  measurand: string | null;
  context: string | null;
  phase: string | null;
  location: string | null;
  unit: string | null;
  unitMultiplier: number;
};

type TransactionLookupResponse = {
  data?: {
    transaction?: ChargingTransaction | null;
  };
  errors?: Array<{
    message?: string;
    path?: Array<string | number>;
  }>;
};

type TransactionDataResponse = {
  data?: {
    transactionCompleteness?: TransactionCompleteness | null;
    transactionMeterSamples?: TransactionMeterSample[] | null;
  };
  errors?: Array<{
    message?: string;
    path?: Array<string | number>;
  }>;
};

export type TransactionInspectorSnapshot =
  | {
      state: "live";
      transaction: ChargingTransaction;
      completeness: TransactionCompleteness;
      meterSamples: TransactionMeterSample[];
    }
  | {
      state: "not-found";
    }
  | {
      state: "unavailable";
      message: string;
    };

export type SessionCompletenessSectionResult =
  | {
      state: "live";
      completeness: TransactionCompleteness;
    }
  | {
      state: "unavailable";
      message: string;
    };

export type SessionMeterSamplesSectionResult =
  | {
      state: "live";
      samples: TransactionMeterSample[];
    }
  | {
      state: "unavailable";
      samples: [];
      message: string;
    };

export type SessionPageDataSnapshot =
  | {
      state: "not-found";
    }
  | {
      state: "unavailable";
      message: string;
    }
  | {
      state: "live";
      transaction: ChargingTransaction;
      completeness: SessionCompletenessSectionResult;
      meterSamples: SessionMeterSamplesSectionResult;
    };

const TRANSACTION_LOOKUP_QUERY = `
  query OperatorTransaction(
    $stationId: ID!
    $transactionId: ID!
  ) {
    transaction(
      stationId: $stationId
      transactionId: $transactionId
    ) {
      stationId
      transactionId
      evseId
      connectorId
      status
      startedAt
      endedAt
      lastSequenceNumber
    }
  }
`;

const TRANSACTION_DATA_QUERY = `
  query OperatorTransactionData(
    $stationId: ID!
    $transactionId: ID!
  ) {
    transactionCompleteness(
      stationId: $stationId
      transactionId: $transactionId
    ) {
      status
      firstSequenceNumber
      lastSequenceNumber
      missingSequenceNumbers
    }

    transactionMeterSamples(
      stationId: $stationId
      transactionId: $transactionId
    ) {
      sequenceNumber
      sampledAt
      value
      measurand
      context
      phase
      location
      unit
      unitMultiplier
    }
  }
`;

export async function getTransactionInspector(
  stationId: string,
  transactionId: string,
): Promise<TransactionInspectorSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;

  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
    };
  }

  const variables = {
    stationId,
    transactionId,
  };

  try {
    const lookupResponse = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: TRANSACTION_LOOKUP_QUERY,
        variables,
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!lookupResponse.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${lookupResponse.status}.`,
      };
    }

    const lookupPayload =
      (await lookupResponse.json()) as TransactionLookupResponse;

    if (!lookupPayload.data || !("transaction" in lookupPayload.data) || (lookupPayload.data.transaction !== null && !validTransaction(lookupPayload.data.transaction))) throw new Error("Missing transaction lookup");

    if (lookupPayload.errors?.length) {
      return {
        state: "unavailable",
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    const transaction =
      lookupPayload.data?.transaction ?? null;

    if (!transaction) {
      return {
        state: "not-found",
      };
    }

    const dataResponse = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: TRANSACTION_DATA_QUERY,
        variables,
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!dataResponse.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${dataResponse.status}.`,
      };
    }

    const dataPayload =
      (await dataResponse.json()) as TransactionDataResponse;

    if (!validCompleteness(dataPayload.data?.transactionCompleteness) || !Array.isArray(dataPayload.data?.transactionMeterSamples) || !dataPayload.data.transactionMeterSamples.every(validMeterSample)) throw new Error("Missing transaction data");

    if (dataPayload.errors?.length) {
      return {
        state: "unavailable",
        message: "Station data could not be loaded. Try again shortly.",
      };
    }

    if (!dataPayload.data) {
      return {
        state: "unavailable",
        message:
          "Transaction operational data was not returned.",
      };
    }

    return {
      state: "live",
      transaction,
      completeness:
        dataPayload.data.transactionCompleteness!,
      meterSamples:
        dataPayload.data.transactionMeterSamples ?? [],
    };
  } catch {
    return {
      state: "unavailable",
      message: "Station API could not be reached.",
    };
  }
}

/**
 * Loads the canonical session detail page data while keeping lookup 404/error
 * semantics strict and failing sequence completeness and meter samples independently.
 */
export async function getSessionPageData(
  stationId: string,
  transactionId: string,
): Promise<SessionPageDataSnapshot> {
  const endpoint = process.env.STATION_GRAPHQL_URL;

  if (!endpoint) {
    return {
      state: "unavailable",
      message: "Station API is not configured.",
    };
  }

  const variables = {
    stationId,
    transactionId,
  };

  let transaction: ChargingTransaction;

  try {
    const lookupResponse = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: TRANSACTION_LOOKUP_QUERY,
        variables,
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!lookupResponse.ok) {
      return {
        state: "unavailable",
        message: `Station API returned HTTP ${lookupResponse.status}.`,
      };
    }

    const lookupPayload =
      (await lookupResponse.json()) as TransactionLookupResponse;

    const { errorFields, hasAnyError } = extractGraphqlErrorState(
      lookupPayload.errors,
    );
    const lookupData = lookupPayload.data;

    if (!lookupData || !("transaction" in lookupData)) {
      return {
        state: "unavailable",
        message: "Session data could not be loaded. Try again shortly.",
      };
    }

    if (
      errorFields.has("transaction") ||
      (hasAnyError && lookupData.transaction === null) ||
      hasAnyError
    ) {
      return {
        state: "unavailable",
        message: "Session data could not be loaded. Try again shortly.",
      };
    }

    if (lookupData.transaction === null) {
      return {
        state: "not-found",
      };
    }

    if (
      lookupData.transaction === undefined ||
      !validTransaction(lookupData.transaction)
    ) {
      return {
        state: "unavailable",
        message: "Session data could not be loaded. Try again shortly.",
      };
    }

    transaction = lookupData.transaction;
  } catch {
    return {
      state: "unavailable",
      message: "Station API could not be reached.",
    };
  }

  try {
    const dataResponse = await fetch(endpoint, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        ...await getAuthHeaders(),
      },
      body: JSON.stringify({
        query: TRANSACTION_DATA_QUERY,
        variables,
      }),
      cache: "no-store",
      redirect: "error",
      signal: AbortSignal.timeout(5000),
    });

    if (!dataResponse.ok) {
      return {
        state: "live",
        transaction,
        completeness: {
          state: "unavailable",
          message: `Station API returned HTTP ${dataResponse.status}.`,
        },
        meterSamples: {
          state: "unavailable",
          samples: [],
          message: `Station API returned HTTP ${dataResponse.status}.`,
        },
      };
    }

    const dataPayload =
      (await dataResponse.json()) as TransactionDataResponse;

    const { errorFields, hasUnpathedError } = extractGraphqlErrorState(
      dataPayload.errors,
    );
    const operationalData = dataPayload.data;

    const completenessValid =
      Boolean(operationalData) &&
      !errorFields.has("transactionCompleteness") &&
      !(hasUnpathedError && errorFields.size === 0 && !operationalData?.transactionCompleteness) &&
      validCompleteness(operationalData?.transactionCompleteness);

    const completeness: SessionCompletenessSectionResult =
      completenessValid && operationalData?.transactionCompleteness
        ? {
            state: "live",
            completeness: operationalData.transactionCompleteness,
          }
        : {
            state: "unavailable",
            message:
              "Sequence completeness could not be loaded. Try again shortly.",
          };

    const samplesValid =
      Boolean(operationalData) &&
      !errorFields.has("transactionMeterSamples") &&
      !(hasUnpathedError && errorFields.size === 0 && !operationalData?.transactionMeterSamples) &&
      Array.isArray(operationalData?.transactionMeterSamples) &&
      operationalData.transactionMeterSamples.every(validMeterSample);

    const meterSamples: SessionMeterSamplesSectionResult =
      samplesValid && Array.isArray(operationalData?.transactionMeterSamples)
        ? {
            state: "live",
            samples: operationalData.transactionMeterSamples,
          }
        : {
            state: "unavailable",
            samples: [],
            message:
              "Session measurements could not be loaded. Try again shortly.",
          };

    return {
      state: "live",
      transaction,
      completeness,
      meterSamples,
    };
  } catch {
    return {
      state: "live",
      transaction,
      completeness: {
        state: "unavailable",
        message: "Sequence completeness could not be reached.",
      },
      meterSamples: {
        state: "unavailable",
        samples: [],
        message: "Session measurements could not be reached.",
      },
    };
  }
}

function extractGraphqlErrorState(
  errors:
    | Array<{
        message?: string;
        path?: Array<string | number>;
      }>
    | undefined,
): {
  errorFields: Set<string>;
  hasUnpathedError: boolean;
  hasAnyError: boolean;
} {
  const list = Array.isArray(errors) ? errors : [];
  const errorFields = new Set<string>();
  let hasUnpathedError = false;

  for (const err of list) {
    const rootField = Array.isArray(err?.path) ? err.path[0] : undefined;
    if (typeof rootField === "string" && rootField.length > 0) {
      errorFields.add(rootField);
    } else {
      hasUnpathedError = true;
    }
  }

  return {
    errorFields,
    hasUnpathedError,
    hasAnyError: list.length > 0,
  };
}
function record(value: unknown): Record<string, unknown> {
  return value !== null && typeof value === "object" && !Array.isArray(value) ? value as Record<string, unknown> : {};
}
function fields(value: unknown, strings: string[], numbers: string[] = []): boolean {
  const data = record(value);
  return strings.every(key => typeof data[key] === "string") && numbers.every(key => Number.isSafeInteger(data[key]));
}
function validStation(value: unknown): boolean {
  return fields(value, ["id", "name"]) && ["ONLINE", "OFFLINE"].includes(String(record(value).status));
}
function validConnector(value: unknown): boolean {
  return fields(value, ["statusUpdatedAt"], ["evseId", "connectorId"]) &&
    ["AVAILABLE", "OCCUPIED", "RESERVED", "UNAVAILABLE", "FAULTED"].includes(String(record(value).status));
}
function validTransaction(value: unknown): boolean {
  const data = record(value);
  return fields(value, ["stationId", "transactionId", "startedAt"], ["evseId", "connectorId", "lastSequenceNumber"]) &&
    ["ACTIVE", "ENDED"].includes(String(data.status)) && (data.endedAt === null || typeof data.endedAt === "string");
}
function validCompleteness(value: unknown): boolean {
  const data = record(value);
  return ["IN_PROGRESS", "COMPLETE", "INCOMPLETE", "UNBOUNDED_SEQUENCE_GAP", "UNKNOWN"].includes(String(data.status)) &&
    Number.isSafeInteger(data.lastSequenceNumber) && (data.firstSequenceNumber === null || Number.isSafeInteger(data.firstSequenceNumber)) &&
    Array.isArray(data.missingSequenceNumbers) && data.missingSequenceNumbers.every(Number.isSafeInteger);
}
function validNetworkTransaction(value: unknown): boolean {
  const data = record(value);
  return validTransaction(data.transaction) && validCompleteness(data.completeness);
}
function validTransactionPage(value: unknown): boolean {
  const data = record(value);
  return fields(value, [], ["page", "size", "totalElements", "totalPages"]) &&
    ["page", "size", "totalElements", "totalPages"].every(key => (data[key] as number) >= 0) &&
    typeof data.hasNext === "boolean" && Array.isArray(data.content) && data.content.every(validNetworkTransaction);
}
function validMeterSample(value: unknown): boolean {
  const data = record(value);
  return fields(value, ["sampledAt", "value"], ["sequenceNumber", "unitMultiplier"]) &&
    ["measurand", "context", "phase", "location", "unit"].every(key => data[key] === null || typeof data[key] === "string");
}

function validStationCommand(value: unknown): boolean {
  const data = record(value);
  return fields(value, ["id", "stationId", "action"]) && typeof data.status === "string";
}

async function executeStationMutation<T>(
  query: string,
  variables: Record<string, unknown>,
): Promise<T> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) {
    throw new Error("Station API is not configured.");
  }
  const authHeaders = await getMutationAuthHeaders();
  if (!authHeaders) {
    throw new Error("Operator action denied");
  }

  const response = await fetch(endpoint, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      ...authHeaders,
    },
    body: JSON.stringify({ query, variables }),
    cache: "no-store",
    redirect: "error",
    signal: AbortSignal.timeout(6000),
  });

  if (!response.ok) {
    throw new Error(`Station API returned HTTP ${response.status}`);
  }

  const payload = (await response.json()) as {
    data?: T;
    errors?: Array<{ message?: string }>;
  };

  if (payload.errors?.length) {
    throw new Error("Station command was denied.");
  }
  if (!payload.data) {
    throw new Error("Station command response was empty.");
  }
  return payload.data;
}

export async function requestStartTransactionAction(input: {
  stationId: string;
  organizationId?: string | null;
  evseId: number;
  idToken: string;
  remoteStartId?: string | null;
  idempotencyKey?: string | null;
}): Promise<StationCommand> {
  const data = await executeStationMutation<{ requestStartTransaction: StationCommand }>(
    `
    mutation OperatorRequestStart($input: RequestStartTransactionInput!) {
      requestStartTransaction(input: $input) {
        id
        stationId
        action
        status
        idempotencyKey
        transactionId
        evseId
        remoteStartId
        requestedAt
        expiresAt
        respondedAt
        observedAt
      }
    }
  `,
    {
      input: {
        stationId: input.stationId,
        organizationId: input.organizationId ?? undefined,
        evseId: input.evseId,
        idToken: input.idToken,
        remoteStartId: input.remoteStartId ?? undefined,
        idempotencyKey: input.idempotencyKey ?? undefined,
      },
    },
  );

  if (!validStationCommand(data.requestStartTransaction)) {
    throw new Error("Station command response was malformed.");
  }
  return data.requestStartTransaction;
}

export async function requestStopTransactionAction(input: {
  stationId: string;
  organizationId?: string | null;
  transactionId: string;
  idempotencyKey?: string | null;
}): Promise<StationCommand> {
  const data = await executeStationMutation<{ requestStopTransaction: StationCommand }>(
    `
    mutation OperatorRequestStop($input: RequestStopTransactionInput!) {
      requestStopTransaction(input: $input) {
        id
        stationId
        action
        status
        idempotencyKey
        transactionId
        evseId
        remoteStartId
        requestedAt
        expiresAt
        respondedAt
        observedAt
      }
    }
  `,
    {
      input: {
        stationId: input.stationId,
        organizationId: input.organizationId ?? undefined,
        transactionId: input.transactionId,
        idempotencyKey: input.idempotencyKey ?? undefined,
      },
    },
  );

  if (!validStationCommand(data.requestStopTransaction)) {
    throw new Error("Station command response was malformed.");
  }
  return data.requestStopTransaction;
}

/**
 * CORE-03 capability metadata update. Null ratings remain unknown; does not
 * enable live hardware verification or invent supported commands.
 */
export async function updateConnectorCapabilityAction(input: {
  organizationId: string;
  stationId: string;
  evseId: number;
  connectorId: number;
  connectorStandard?: string | null;
  powerType?: string | null;
  ratedCurrentAmps?: number | null;
  ratedPowerKw?: number | null;
  capabilitySource?: string | null;
  expectedCapabilityVersion: number;
}): Promise<StationConnector> {
  const data = await executeStationMutation<{ updateConnectorCapability: StationConnector }>(
    `
    mutation OperatorUpdateConnectorCapability($input: UpdateConnectorCapabilityInput!) {
      updateConnectorCapability(input: $input) {
        evseId
        connectorId
        status
        statusUpdatedAt
        supportedCommandsJson
        definitivelyAvailable
        statusFreshness
        connectorStandard
        powerType
        ratedCurrentAmps
        ratedPowerKw
        capabilitySource
        capabilityVerifiedAt
        capabilityVersion
      }
    }
  `,
    {
      input: {
        organizationId: input.organizationId,
        stationId: input.stationId,
        evseId: input.evseId,
        connectorId: input.connectorId,
        connectorStandard: input.connectorStandard ?? null,
        powerType: input.powerType ?? null,
        ratedCurrentAmps: input.ratedCurrentAmps ?? null,
        ratedPowerKw: input.ratedPowerKw ?? null,
        capabilitySource: input.capabilitySource ?? null,
        expectedCapabilityVersion: input.expectedCapabilityVersion,
      },
    },
  );

  if (!validConnector(data.updateConnectorCapability)) {
    throw new Error("Connector capability response was malformed.");
  }
  return data.updateConnectorCapability;
}
