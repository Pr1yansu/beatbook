import Image from "next/image";
import Link from "next/link";
import { Logo } from "@/components/Logo";
import { ButtonLink } from "./ButtonLink";
import { Proof } from "./Proof";
import { Start } from "./Start";
import { Team } from "./Team";

/** The page for people who don't know Beatbook yet. Every picture is the real app. */
export function Welcome() {
  return (
    <div className="mx-auto grid max-w-[1440px] gap-4 p-4 lg:gap-6 lg:p-6">
      <header className="flex items-center justify-between gap-3 px-2">
        <Logo />
        <nav aria-label="Account" className="flex items-center gap-1 sm:gap-3">
          <Link href="/login" className="grid min-h-12 place-items-center rounded-full px-4 font-semibold text-primary transition-colors hover:bg-quiet">
            Sign in
          </Link>
          <span className="hidden sm:block">
            <ButtonLink href="/register">Register</ButtonLink>
          </span>
        </nav>
      </header>
      <main className="grid gap-4 lg:gap-6">
        <Hero />
        <Team />
        <Proof />
        <Start />
      </main>
      <Footer />
    </div>
  );
}

function Hero() {
  return (
    <section className="relative grid overflow-hidden rounded-[44px] bg-sky text-on-sky lg:h-[calc(100dvh-7.5rem)] lg:max-h-[860px] lg:min-h-[600px] lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
      <div className="self-center p-7 pt-10 sm:p-12 lg:pr-4">
        <h1 className="text-[2.6rem] leading-[1.05] font-bold tracking-tight text-balance sm:text-6xl xl:text-7xl">
          Field sales that works without signal
        </h1>
        <p className="mt-6 max-w-md text-lg sm:text-xl">
          A CRM for distributors. Reps take orders on their phone, online or not, and the office gets each one exactly once.
        </p>
        <div className="mt-9 flex flex-wrap gap-3">
          <ButtonLink href="/demo" large>
            Try the demo
          </ButtonLink>
          <ButtonLink href="/register" large look="white">
            Register your company
          </ButtonLink>
        </div>
      </div>
      <div className="relative h-72 sm:h-[26rem] lg:h-auto">
        <Image
          src="/product/today.webp"
          alt="A manager's day in Beatbook, with each rep's visits and orders"
          width={2880}
          height={1800}
          priority
          sizes="(min-width: 1024px) 70vw, 130vw"
          className="absolute top-2 left-7 h-full w-auto max-w-none rounded-tl-[28px] object-cover object-left-top shadow-2xl shadow-on-sky/20 motion-safe:animate-rise sm:left-12 lg:top-[12%] lg:left-4"
        />
        <Image
          src="/product/phone.webp"
          alt="The same day on a rep's phone"
          width={1080}
          height={2400}
          priority
          sizes="(min-width: 1024px) 16rem, 9rem"
          className="absolute right-5 -bottom-10 w-32 rounded-[22px] border-4 border-ink shadow-2xl shadow-on-sky/40 motion-safe:animate-rise-late sm:right-10 sm:w-44 lg:right-10 lg:-bottom-16 lg:w-[min(15rem,26dvh)] lg:rounded-[34px] lg:border-[6px]"
        />
      </div>
    </section>
  );
}

function Footer() {
  const link = "inline-block py-2 font-semibold text-primary underline-offset-4 hover:underline";
  return (
    <footer className="flex flex-wrap items-center justify-between gap-x-8 gap-y-1 px-4 py-4 text-muted">
      <p>
        A personal project by{" "}
        <a href="https://priyansuchowdhury.vercel.app" className={link}>
          Priyansu Chowdhury
        </a>
      </p>
      <p className="flex flex-wrap gap-x-6">
        <a href="https://github.com/Pr1yansu/beatbook" className={link}>
          Code
        </a>
        <a href="https://github.com/Pr1yansu/beatbook/releases/latest" className={link}>
          Android app
        </a>
      </p>
    </footer>
  );
}
