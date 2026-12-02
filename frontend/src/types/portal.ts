export type Role = 'public' | 'passenger' | 'staff' | 'admin';

export type FlightStatus =
  | 'scheduled'
  | 'boarding'
  | 'departed'
  | 'delayed'
  | 'cancelled';

export type TicketStatus = 'booked' | 'checked_in' | 'boarded';

export interface Flight {
  id: string;
  flightNumber: string;
  airline: string;
  origin: string;
  destination: string;
  departureTime: string;
  gate: string;
  status: FlightStatus;
}

export interface Ticket {
  id: string;
  pnr: string;
  passengerName: string;
  flightNumber: string;
  route: string;
  departureTime: string;
  seat: string;
  gate: string;
  status: TicketStatus;
}

export interface GateInfo {
  code: string;
  terminal: string;
  status: 'open' | 'occupied' | 'closed';
  assignedFlight?: string;
}

export interface LoungeInfo {
  id: string;
  name: string;
  terminal: string;
  guests: number;
  capacity: number;
}