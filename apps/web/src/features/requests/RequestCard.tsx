import { Avatar } from "@/components/Avatar";
import { Button } from "@/components/Button";
import { Notice } from "@/components/Notice";
import { type Provider, ProviderSign } from "@/features/session/providers";
import { phoneNumber, relativeDay } from "@/lib/format";
import type { Request } from "./requests";

type Props = { request: Request; busy: boolean; onApprove: () => void; onDecline: () => void };

export function RequestCard({ request, busy, onApprove, onDecline }: Props) {
  return (
    <li className="flex flex-col gap-6 rounded-[36px] bg-white p-6 sm:p-7">
      <div className="flex items-start gap-4">
        <Avatar name={request.company} />
        <div className="min-w-0 flex-1">
          <h2 className="text-xl font-bold wrap-anywhere">{request.company}</h2>
          <p className="text-muted">Asked {relativeDay(request.createdAt).toLowerCase()}</p>
        </div>
      </div>
      <dl className="grid gap-4 sm:grid-cols-2">
        <Fact name="Admin">{request.person}</Fact>
        <Fact name="Mobile number">{phoneNumber(request.phone)}</Fact>
        {request.provider && (
          <Fact name="Signs in with" wide>
            <span className="flex items-center gap-2.5">
              <ProviderSign provider={request.provider.toLowerCase() as Provider} />
              <span className="min-w-0 wrap-anywhere">{request.label}</span>
            </span>
          </Fact>
        )}
      </dl>
      {request.phoneTaken && (
        <Notice>This number belongs to somebody in Beatbook already. They have to register with another one.</Notice>
      )}
      <div className="mt-auto flex flex-wrap gap-3">
        <Button disabled={busy || request.phoneTaken} onClick={onApprove}>
          Approve<span className="sr-only"> {request.company}</span>
        </Button>
        <Button look="quiet" disabled={busy} onClick={onDecline}>
          Decline<span className="sr-only"> {request.company}</span>
        </Button>
      </div>
    </li>
  );
}

function Fact({ name, wide, children }: { name: string; wide?: boolean; children: React.ReactNode }) {
  return (
    <div className={`min-w-0 ${wide ? "sm:col-span-2" : ""}`}>
      <dt className="text-sm text-muted">{name}</dt>
      <dd className="font-semibold wrap-anywhere">{children}</dd>
    </div>
  );
}
