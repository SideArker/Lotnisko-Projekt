import { Flight, GateInfo, LoungeInfo, Ticket } from '../../types/portal';

export const INITIAL_FLIGHTS: Flight[] = [
  {
    id: 'fl-1',
    flightNumber: 'LO3901',
    airline: 'LOT Polish Airlines',
    origin: 'KRK',
    destination: 'WAW',
    departureTime: '08:15',
    gate: 'A04',
    status: 'boarding',
  },
  {
    id: 'fl-2',
    flightNumber: 'FR1942',
    airline: 'Ryanair',
    origin: 'KRK',
    destination: 'STN',
    departureTime: '09:40',
    gate: 'B11',
    status: 'scheduled',
  },
  {
    id: 'fl-3',
    flightNumber: 'LH1621',
    airline: 'Lufthansa',
    origin: 'KRK',
    destination: 'MUC',
    departureTime: '11:05',
    gate: 'A07',
    status: 'delayed',
  },
];

export const INITIAL_TICKETS: Ticket[] = [
  {
    id: 'tck-1',
    pnr: 'KRK84N',
    passengerName: 'Jan Kowalski',
    flightNumber: 'LO3901',
    route: 'KRK → WAW',
    departureTime: '08:15',
    seat: '14A',
    gate: 'A04',
    status: 'booked',
  },
];

export const INITIAL_GATES: GateInfo[] = [
  { code: 'A04', terminal: 'T1', status: 'occupied', assignedFlight: 'LO3901' },
  { code: 'A07', terminal: 'T1', status: 'occupied', assignedFlight: 'LH1621' },
  { code: 'B11', terminal: 'T1', status: 'open' },
  { code: 'B14', terminal: 'T1', status: 'closed' },
];

export const INITIAL_LOUNGES: LoungeInfo[] = [
  {
    id: 'lng-1',
    name: 'Salon Biznesowy T1',
    terminal: 'T1',
    guests: 34,
    capacity: 60,
  },
];

export const FLIGHT_STATUS_LABELS: Record<Flight['status'], string> = {
  scheduled: 'Planowy',
  boarding: 'Boarding',
  departed: 'Wystartował',
  delayed: 'Opóźniony',
  cancelled: 'Odwołany',
};