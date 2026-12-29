# Registos do ensaio da promoção (29/12/2026)

O `promotion.md` que cada build arquivou, num Jenkins temporário com um registo de imagens local ([contexto](../promotion.md#4-resultados)).

## A: automático até produção

**lms-books, lms-books-cd #2: SUCCESS**

- 2026-12-29 14:26:22 Candidate: `2.0.2-87ab01e` (`127.0.0.1:5000/rafaelbrandao04/lms-books@sha256:a7fef406444f1c93cb3c5581723fd6c11b786965202e8aa44bd583bdc7844213`), commit `87ab01ed4fe739a94c5a1405b7884341c8deed12`, from lms-books-ci #2
- 2026-12-29 14:29:54 development: created with the versions of production
- 2026-12-29 14:30:14 development: contracts compatible with what runs there
- 2026-12-29 14:32:21 development: `2.0.2-87ab01e` deployed and tested (before: `fac533a`)
- 2026-12-29 14:37:49 staging: created with the versions of production
- 2026-12-29 14:38:06 staging: contracts compatible with what runs there
- 2026-12-29 14:40:05 staging: `2.0.2-87ab01e` deployed and tested (before: `fac533a`)
- 2026-12-29 14:43:01 production: contracts compatible with what runs there
- 2026-12-29 14:44:50 production: `2.0.2-87ab01e` deployed and tested (before: `fac533a`)

## A: falha em Staging

**lms-books, lms-books-cd #8: FAILURE**

- 2026-12-29 15:39:32 WET Candidate: `2.0.2-fac533a` (`127.0.0.1:5000/rafaelbrandao04/lms-books@sha256:93788c34ee9c868b029f8a9dd7954c2c040f278dde0fb81a28e873b99963457d`), commit `fac533ac05fb64770b43c2ebbbbb1bded9ee667b`, from lms-books-ci #1
- 2026-12-29 15:39:46 WET development: contracts compatible with what runs there
- 2026-12-29 15:41:46 WET development: `2.0.2-fac533a` deployed and tested (before: `87ab01e`)
- 2026-12-29 15:42:53 WET staging: created with the versions of production
- 2026-12-29 15:43:10 WET staging: contracts compatible with what runs there
- 2026-12-29 15:45:14 WET staging: `2.0.2-fac533a` deployed, but the tests failed
- 2026-12-29 15:47:16 WET staging: back to `87ab01e`, tested

## A: falha em produção

**lms-books, lms-books-cd #10: FAILURE**

- 2026-12-29 15:59:59 WET Candidate: `2.0.2-fac533a` (`127.0.0.1:5000/rafaelbrandao04/lms-books@sha256:93788c34ee9c868b029f8a9dd7954c2c040f278dde0fb81a28e873b99963457d`), commit `fac533ac05fb64770b43c2ebbbbb1bded9ee667b`, from lms-books-ci #1
- 2026-12-29 16:00:56 WET development: created with the versions of production
- 2026-12-29 16:01:13 WET development: contracts compatible with what runs there
- 2026-12-29 16:03:20 WET development: `2.0.2-fac533a` deployed and tested (before: `87ab01e`)
- 2026-12-29 16:04:29 WET staging: created with the versions of production
- 2026-12-29 16:04:44 WET staging: contracts compatible with what runs there
- 2026-12-29 16:06:44 WET staging: `2.0.2-fac533a` deployed and tested (before: `87ab01e`)
- 2026-12-29 16:07:10 WET production: contracts compatible with what runs there
- 2026-12-29 16:09:03 WET production: `2.0.2-fac533a` deployed, but the tests failed
- 2026-12-29 16:10:24 WET production: back to `87ab01e`, tested

## A: imagem sem contratos

**lms-books, lms-books-cd #7: FAILURE**

- 2026-12-29 15:14:49 WET Candidate: `2.0.2-3ad3b6e` (`127.0.0.1:5000/rafaelbrandao04/lms-books@sha256:bb98c6b1da4030340ff941254cc647cd6d5801a37df2ea50a82c375cbd69ff9c`), commit `3ad3b6e8cd0348808925e3ce55d064f9f90996f2`, from lms-books-ci #4
- 2026-12-29 15:15:45 WET development: created with the versions of production
- 2026-12-29 15:17:08 WET development: **refused by the contracts** (can-i-deploy), nothing was changed

## A: build do CI sem imagem

**lms-books, lms-books-cd #6: NOT_BUILT**

- nothing done

## B: aprovado

**lms-authnusers, lms-authnusers-cd #2: SUCCESS**

- 2026-12-29 14:35:12 Candidate: `0.0.1-SNAPSHOT-c0c29b8` (`127.0.0.1:5000/rafaelbrandao04/lms-authnusers@sha256:30e2a74cb140e354b63eebcfc2f3220cf891264fa475f64949093c525fa2df7c`), commit `c0c29b8edfd98870ef7f03330a7f73697b2ed28f`, from lms-authnusers-ci #2
- 2026-12-29 14:41:14 development: created with the versions of production
- 2026-12-29 14:41:29 development: contracts compatible with what runs there
- 2026-12-29 14:42:36 development: `0.0.1-SNAPSHOT-c0c29b8` deployed and tested (before: `c95c8b3`)
- 2026-12-29 14:45:57 staging: created with the versions of production
- 2026-12-29 14:46:12 staging: contracts compatible with what runs there
- 2026-12-29 14:47:19 staging: `0.0.1-SNAPSHOT-c0c29b8` deployed and tested (before: `c95c8b3`)
- 2026-12-29 14:47:24 Notification sent with the link to Staging (http://localhost:8300)
- 2026-12-29 14:48:28 Decision: **approved** by `ana` after 63 s: Swagger and login checked in Staging
- 2026-12-29 14:48:45 production: contracts compatible with what runs there
- 2026-12-29 14:49:54 production: `0.0.1-SNAPSHOT-c0c29b8` deployed and tested (before: `c95c8b3`)

## B: rejeitado

**lms-authnusers, lms-authnusers-cd #3: ABORTED**

- 2026-12-29 14:50:32 WET Candidate: `0.0.1-SNAPSHOT-c95c8b3` (`127.0.0.1:5000/rafaelbrandao04/lms-authnusers@sha256:3017dfb480fc990c8eae700250a5eb4a981f544e8ab28bbfa338f495c25a9145`), commit `c95c8b360b737dbe626df89a408839d1b76dd145`, from lms-authnusers-ci #1
- 2026-12-29 14:51:39 WET development: created with the versions of production
- 2026-12-29 14:51:54 WET development: contracts compatible with what runs there
- 2026-12-29 14:53:01 WET development: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 14:54:31 WET staging: created with the versions of production
- 2026-12-29 14:54:46 WET staging: contracts compatible with what runs there
- 2026-12-29 14:55:53 WET staging: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 14:55:58 WET Notification sent with the link to Staging (http://localhost:8300)
- 2026-12-29 14:56:00 WET Decision: **rejected** by `ana` after 1 s: Search by name is wrong

## B: botão Abort

**lms-authnusers, lms-authnusers-cd #7: ABORTED**

- 2026-12-29 15:24:46 WET Candidate: `0.0.1-SNAPSHOT-c95c8b3` (`127.0.0.1:5000/rafaelbrandao04/lms-authnusers@sha256:3017dfb480fc990c8eae700250a5eb4a981f544e8ab28bbfa338f495c25a9145`), commit `c95c8b360b737dbe626df89a408839d1b76dd145`, from lms-authnusers-ci #1
- 2026-12-29 15:25:42 WET development: created with the versions of production
- 2026-12-29 15:25:57 WET development: contracts compatible with what runs there
- 2026-12-29 15:27:03 WET development: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 15:28:12 WET staging: created with the versions of production
- 2026-12-29 15:28:27 WET staging: contracts compatible with what runs there
- 2026-12-29 15:29:33 WET staging: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 15:29:38 WET Notification sent with the link to Staging (http://localhost:8300)
- 2026-12-29 15:29:42 WET Decision: **rejected** after 2 s: aborted, without the form (the log says by whom)

## B: expirado

**lms-authnusers, lms-authnusers-cd #6: ABORTED**

- 2026-12-29 15:18:20 WET Candidate: `0.0.1-SNAPSHOT-c95c8b3` (`127.0.0.1:5000/rafaelbrandao04/lms-authnusers@sha256:3017dfb480fc990c8eae700250a5eb4a981f544e8ab28bbfa338f495c25a9145`), commit `c95c8b360b737dbe626df89a408839d1b76dd145`, from lms-authnusers-ci #1
- 2026-12-29 15:19:16 WET development: created with the versions of production
- 2026-12-29 15:19:31 WET development: contracts compatible with what runs there
- 2026-12-29 15:20:38 WET development: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 15:21:47 WET staging: created with the versions of production
- 2026-12-29 15:22:01 WET staging: contracts compatible with what runs there
- 2026-12-29 15:23:08 WET staging: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 15:23:13 WET Notification sent with the link to Staging (http://localhost:8300)
- 2026-12-29 15:24:14 WET Decision: **expired** after 60 s

## B: sem aprovação

**lms-authnusers, lms-authnusers-cd #5: FAILURE**

- 2026-12-29 15:02:53 WET Candidate: `0.0.1-SNAPSHOT-c95c8b3` (`127.0.0.1:5000/rafaelbrandao04/lms-authnusers@sha256:3017dfb480fc990c8eae700250a5eb4a981f544e8ab28bbfa338f495c25a9145`), commit `c95c8b360b737dbe626df89a408839d1b76dd145`, from lms-authnusers-ci #1
- 2026-12-29 15:03:59 WET development: created with the versions of production
- 2026-12-29 15:04:14 WET development: contracts compatible with what runs there
- 2026-12-29 15:05:21 WET development: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 15:06:33 WET staging: created with the versions of production
- 2026-12-29 15:06:48 WET staging: contracts compatible with what runs there
- 2026-12-29 15:07:55 WET staging: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 15:07:55 WET production: **refused**, this image has no approval

## B: aprovado, com falha em produção

**lms-authnusers, lms-authnusers-cd #8: FAILURE**

- 2026-12-29 15:30:15 WET Candidate: `0.0.1-SNAPSHOT-c95c8b3` (`127.0.0.1:5000/rafaelbrandao04/lms-authnusers@sha256:3017dfb480fc990c8eae700250a5eb4a981f544e8ab28bbfa338f495c25a9145`), commit `c95c8b360b737dbe626df89a408839d1b76dd145`, from lms-authnusers-ci #1
- 2026-12-29 15:31:12 WET development: created with the versions of production
- 2026-12-29 15:31:27 WET development: contracts compatible with what runs there
- 2026-12-29 15:32:33 WET development: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 15:33:43 WET staging: created with the versions of production
- 2026-12-29 15:33:58 WET staging: contracts compatible with what runs there
- 2026-12-29 15:35:03 WET staging: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 15:35:09 WET Notification sent with the link to Staging (http://localhost:8300)
- 2026-12-29 15:35:11 WET Decision: **approved** by `ana` after 2 s: ok
- 2026-12-29 15:35:27 WET production: contracts compatible with what runs there
- 2026-12-29 15:36:33 WET production: `0.0.1-SNAPSHOT-c95c8b3` deployed, but the tests failed
- 2026-12-29 15:37:38 WET production: back to `c0c29b8`, tested

## B: servidor de email parado

**lms-authnusers, lms-authnusers-cd #11: FAILURE**

- 2026-12-29 16:16:55 WET Candidate: `0.0.1-SNAPSHOT-c95c8b3` (`127.0.0.1:5000/rafaelbrandao04/lms-authnusers@sha256:3017dfb480fc990c8eae700250a5eb4a981f544e8ab28bbfa338f495c25a9145`), commit `c95c8b360b737dbe626df89a408839d1b76dd145`, from lms-authnusers-ci #1
- 2026-12-29 16:18:02 WET development: created with the versions of production
- 2026-12-29 16:18:18 WET development: contracts compatible with what runs there
- 2026-12-29 16:19:26 WET development: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 16:20:46 WET staging: created with the versions of production
- 2026-12-29 16:21:02 WET staging: contracts compatible with what runs there
- 2026-12-29 16:22:11 WET staging: `0.0.1-SNAPSHOT-c95c8b3` deployed and tested (before: `c0c29b8`)
- 2026-12-29 16:22:16 WET Notification **not sent**: there is no approval without it, so production does not change
