import { FLIGHT_STATUS_LABELS } from '../data/mock/mockPortalData.ts';
import { Flight } from '../types/portal';

interface StatusBadgeProps {
  status: Flight['status'];
}

export function StatusBadge({ status }: StatusBadgeProps) {
  return (
    <span className={`badge badge--${status}`}>
      <span className="badge__dot" aria-hidden="true" />
      {FLIGHT_STATUS_LABELS[status]}
    </span>
  );
}